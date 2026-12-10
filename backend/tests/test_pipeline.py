"""Testes do backend (dados fictícios apenas aqui — nunca misturar com dados reais)."""
from datetime import date

from backend.models.schemas import CollectedItem
from backend.processors.classify import classify_compatibility
from backend.processors.dedup import deduplicate, normalize_url


def _item(**kw) -> CollectedItem:
    base = dict(
        id="x1",
        title="Estágio em Projetos Editoriais",
        category="job",
        source="PublishNews Empregos",
        url="https://www.publishnews.com.br/emprego/exemplo/",
        published_date="2026-12-01",
        discovered_date="2026-12-10",
        organization="Editora Exemplo",
        location="São Paulo (SP)",
        mode="remoto",
        requirements=["Excel", "inglês intermediário"],
    )
    base.update(kw)
    return CollectedItem(**base)


def test_normalize_url_remove_tracking_e_fragmento():
    assert normalize_url("HTTPS://Exemplo.com/Path/?utm_source=x#frag") == "https://exemplo.com/Path"


def test_deduplicacao_por_url_normalizada():
    a = _item(id="a", url="https://exemplo.com/vaga/?utm_source=news")
    b = _item(id="b", url="https://exemplo.com/vaga")
    assert len(deduplicate([a, b])) == 1


def test_deduplicacao_por_id():
    a = _item(id="mesmo", url="https://exemplo.com/1")
    b = _item(id="mesmo", url="https://exemplo.com/2")
    assert len(deduplicate([a, b])) == 1


def test_compatibilidade_editorial_remota_recente():
    item = classify_compatibility(_item(), date(2026, 12, 10))
    assert item.compatibility_score >= 4.0
    assert item.compatibility_justification  # critérios explícitos, sem inventar dados


def test_compatibilidade_nao_inventa_vaga_expirada():
    # Vaga antiga perde ponto de prazo; o score nunca ultrapassa 5.
    item = _item(published_date="2026-01-01")
    classified = classify_compatibility(item, date(2026, 12, 10))
    assert classified.compatibility_score <= 5.0
    assert any("Prazo" in j for j in classified.compatibility_justification)
