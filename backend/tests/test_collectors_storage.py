"""Testes offline dos parsers dos coletores e da proteção de dados curados.

Nenhum teste acessa a rede: os parsers puros são alimentados com HTML mínimo.
"""
import json
from datetime import date
from pathlib import Path

from backend.collectors.abralic import parse_home
from backend.collectors.iic_events import parse_agenda, parse_pt_abbrev_dates
from backend.collectors.publishnews import extract_organization, parse_listing
from backend.models.schemas import CollectedItem
from backend.processors.classify import classify_compatibility
from backend.storage.json_store import save_run

_PUBLISHNEWS_HTML = """
<html><body>
  <div class="card">
    <a href="/emprego/manole-contrata-estagio-em-projetos-editoriais/">Manole contrata estágio em projetos editoriais</a>
    <span>Barueri (SP) • Híbrido • 27 de outubro de 2026</span>
  </div>
</body></html>
"""

_IIC_HTML = """
<html><body>
  <div class="card">
    <p class="card-title big-heading"><a href="https://iicsanpaolo.esteri.it/pt/gli_eventi/calendario/musica-teste/">Música | Concerto de teste no IIC</a></p>
    <span class="ms-2">Qua Nov 04 2026 Qua Jan 13 2027</span>
    <p class="card-text">Um concerto de teste.</p>
  </div>
</body></html>
"""

_ABRALIC_HTML = """
<html><body>
  <div class="content-inner">
    <div class="post-heading">
      <h1 class="post-title">Normas para envio de artigos</h1>
      <p class="post-meta"><span>23/11/2026</span></p>
    </div>
    <div class="post-content"><p>Texto do aviso.</p></div>
  </div>
  <div class="content-inner"><p>Bloco sem título de post.</p></div>
</body></html>
"""


def test_publishnews_extrai_organizacao_data_local_e_modalidade():
    items = parse_listing(_PUBLISHNEWS_HTML, "2026-12-10")
    assert len(items) == 1
    item = items[0]
    assert item.organization == "Manole"
    assert item.published_date == "2026-10-27"
    assert item.location == "Barueri (SP)"
    assert item.mode == "hibrido"
    assert extract_organization("Vaga de revisor em editora") is None


def test_iic_datas_abreviadas_e_parser():
    assert parse_pt_abbrev_dates("Sex Dez 11 2026 Seg Jan 11 2027") == ["2026-12-11", "2027-01-11"]
    items = parse_agenda(_IIC_HTML, "2026-12-10")
    assert len(items) == 1
    assert items[0].category == "event"
    assert items[0].event_date == "2026-11-04"
    assert items[0].published_date is None  # não inventar data de publicação
    assert "concerto de teste" in (items[0].summary or "").lower()


def test_abralic_parser_home():
    items = parse_home(_ABRALIC_HTML, "2026-12-10")
    assert len(items) == 1
    assert items[0].title == "Normas para envio de artigos"
    assert items[0].published_date == "2026-11-23"
    assert items[0].category == "news"


def test_classify_sem_data_nao_pontua_prazo():
    item = CollectedItem(
        id="s1", title="Estágio editorial", category="job", source="Teste",
        url="https://exemplo.com/vaga", published_date=None, discovered_date="2026-12-10",
    )
    classified = classify_compatibility(item, date(2026, 12, 10))
    justificativa = " ".join(classified.compatibility_justification)
    assert "Prazo (0) — data de publicação não informada" in justificativa


def test_save_run_preserva_curadoria_e_posts(tmp_path: Path):
    data_dir = tmp_path / "data"
    (data_dir / "opportunities").mkdir(parents=True)
    (data_dir / "posts").mkdir(parents=True)
    curada = {
        "id": "curada-1", "title": "Vaga curada manualmente", "organization": "Editora X",
        "url": "https://exemplo.com/curada", "category": "job",
        "publishedDate": "2026-10-01", "discoveredDate": "2026-12-09",
        "compatibilityScore": 4.0, "status": "nova", "saved": True, "applied": False,
    }
    (data_dir / "opportunities" / "opportunities.json").write_text(
        json.dumps([curada], ensure_ascii=False), encoding="utf-8"
    )
    posts = [{"id": "p1", "status": "rascunho"}]
    (data_dir / "posts" / "posts.json").write_text(json.dumps(posts), encoding="utf-8")
    (data_dir / "metadata.json").write_text(
        json.dumps({"repoOwner": "Nome Completo", "repoName": "LinkedIn Manager",
                    "workflowName": "daily-research", "tokenSecret": None, "createdAt": "2026-12-10T00:00:00Z"}),
        encoding="utf-8",
    )

    # Coleta vazia: nada do que já existe pode desaparecer.
    result = save_run(data_dir, [], news=[], events=[])
    assert [o["id"] for o in result["opportunities"]] == ["curada-1"]
    assert result["latest"]["newJobs"] == 1
    assert result["latest"]["newSuggestedPosts"] == 1
    assert result["latest"]["nextResearchSchedule"].endswith("-03:00")

    metadata = json.loads((data_dir / "metadata.json").read_text(encoding="utf-8"))
    assert metadata["workflowName"] == "daily-research.yml"
    assert metadata["repoOwner"] == "" and metadata["repoName"] == ""
    assert "tokenSecret" not in metadata

    # posts.json nunca é sobrescrito pelo armazenamento.
    assert json.loads((data_dir / "posts" / "posts.json").read_text(encoding="utf-8")) == posts

    # Item novo entra ao final, sem duplicar o curado.
    novo = dict(curada, id="nova-1", url="https://exemplo.com/nova", saved=False)
    result2 = save_run(data_dir, [novo, curada])
    assert [o["id"] for o in result2["opportunities"]] == ["curada-1", "nova-1"]
