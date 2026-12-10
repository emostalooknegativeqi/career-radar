"""Armazenamento em JSON (repositório GitHub como fonte central).

Arquivos:
- data/latest.json
- data/metadata.json
- data/history/AAAA-MM-DD.json
- data/opportunities/opportunities.json
- data/news.json e data/events.json (gerados pelos coletores)
- data/posts/posts.json (preservado; nunca sobrescrito por esta camada)

Proteção de dados curados: itens já existentes em opportunities/news/events
(sempre recebidos por curadoria manual ou por execuções anteriores) nunca são
apagados por uma nova coleta. A mesclagem preserva a ordem existente e só
acrescenta itens novos (id/URL inéditos); em caso de conflito de id, o item
existente vence — a curadoria manual tem precedência sobre a coleta.
"""
from __future__ import annotations

import json
from datetime import datetime, timedelta, timezone
from pathlib import Path

_SP_OFFSET = timezone(timedelta(hours=-3))  # America/Sao_Paulo sem horário de verão desde 2019


def _now_sp() -> datetime:
    return datetime.now(_SP_OFFSET)


def _read_json(path: Path, default):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception:  # noqa: BLE001 — arquivo ausente/corrompido não deve derrubar a pipeline
        return default


def _write_json(path: Path, payload) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(payload, ensure_ascii=False, indent=2) + "\n"
    path.write_text(text, encoding="utf-8")


def _merge_preserving(existing: list[dict], new_items: list[dict]) -> list[dict]:
    """Une listas preservando os itens existentes (curados) na ordem original."""
    merged: list[dict] = []
    seen_ids: set[str] = set()
    seen_urls: set[str] = set()

    def _add(item: dict) -> None:
        merged.append(item)
        if item.get("id"):
            seen_ids.add(str(item["id"]))
        if item.get("url"):
            seen_urls.add(str(item["url"]).rstrip("/"))

    for item in existing:
        if isinstance(item, dict):
            _add(item)
    for item in new_items:
        item_id = str(item.get("id", ""))
        item_url = str(item.get("url", "")).rstrip("/")
        if item_id and item_id in seen_ids:
            continue
        if item_url and item_url in seen_urls:
            continue
        _add(item)
    return merged


def save_run(data_dir: Path, opportunities: list[dict], news: list[dict] | None = None, events: list[dict] | None = None) -> dict:
    now = _now_sp()
    today = now.date().isoformat()
    now_iso = now.isoformat()

    collected_counts = {
        "opportunities": len(opportunities),
        "news": len(news or []),
        "events": len(events or []),
    }

    # --- Oportunidades: mescla protegendo a curadoria existente -----------
    opp_path = data_dir / "opportunities" / "opportunities.json"
    existing_opps = _read_json(opp_path, [])
    merged_opps = _merge_preserving(existing_opps if isinstance(existing_opps, list) else [], opportunities)
    _write_json(opp_path, merged_opps)

    # --- Notícias/eventos: mesma proteção; [] coletado nunca apaga o que há
    merged_news: list[dict] = []
    if news is not None:
        existing_news = _read_json(data_dir / "news.json", [])
        merged_news = _merge_preserving(existing_news if isinstance(existing_news, list) else [], news)
        _write_json(data_dir / "news.json", merged_news)

    merged_events: list[dict] = []
    if events is not None:
        existing_events = _read_json(data_dir / "events.json", [])
        merged_events = _merge_preserving(existing_events if isinstance(existing_events, list) else [], events)
        _write_json(data_dir / "events.json", merged_events)

    # --- latest.json: contagens reais do conjunto mesclado -----------------
    latest_path = data_dir / "latest.json"
    previous_latest = _read_json(latest_path, {})
    if not isinstance(previous_latest, dict):
        previous_latest = {}

    posts_count = previous_latest.get("newSuggestedPosts", 0)
    posts_path = data_dir / "posts" / "posts.json"
    existing_posts = _read_json(posts_path, None)
    if isinstance(existing_posts, list):
        posts_count = len([p for p in existing_posts if isinstance(p, dict) and p.get("status") != "publicada_manualmente"])

    active = [o for o in merged_opps if o.get("status") not in ("expirada", "indisponível")]
    top = sorted(active, key=lambda o: o.get("compatibilityScore", 0) or 0, reverse=True)[:5]

    latest = {
        "lastUpdated": now_iso,
        "nextResearchSchedule": f"{today}T08:17:00-03:00",
        "newJobs": len(active),
        "newSuggestedPosts": posts_count if isinstance(posts_count, int) else 0,
        "newsRecent": merged_news[:5],
        "eventsUpcoming": merged_events[:5],
        "topCompatibilityOpportunities": top,
        "favorites": previous_latest.get("favorites", []) if isinstance(previous_latest.get("favorites", []), list) else [],
    }
    _write_json(latest_path, latest)

    # --- Histórico do dia: mescla sem apagar notas existentes -------------
    history_path = data_dir / "history" / f"{today}.json"
    previous_history = _read_json(history_path, {})
    if not isinstance(previous_history, dict):
        previous_history = {}
    history_payload = {
        **previous_history,
        "date": today,
        "researchExecuted": True,
        "newJobsFound": collected_counts["opportunities"],
        "newNewsFound": collected_counts["news"],
        "newEventsFound": collected_counts["events"],
        "newPostsSuggested": 0,
        "executedAt": now_iso,
    }
    _write_json(history_path, history_payload)

    # --- metadata.json: preserva, mas normaliza campos sabidamente errados -
    metadata_path = data_dir / "metadata.json"
    metadata = _read_json(metadata_path, {})
    if not isinstance(metadata, dict) or not metadata:
        metadata = {
            "repoOwner": "",
            "repoName": "",
            "branch": "main",
            "workflowName": "daily-research.yml",
            "permissions": {"contentsRead": True, "actionsWrite": True},
            "createdAt": now_iso,
        }
    else:
        metadata.setdefault("branch", "main")
        metadata["workflowName"] = "daily-research.yml"
        # owner/repo do GitHub não contêm espaços; valores com espaço são nomes de projeto, não coordenadas.
        if " " in str(metadata.get("repoOwner", "")):
            metadata["repoOwner"] = ""
        if " " in str(metadata.get("repoName", "")):
            metadata["repoName"] = ""
        metadata.pop("tokenSecret", None)
        metadata.setdefault("createdAt", now_iso)
    _write_json(metadata_path, metadata)

    return {
        "opportunities": merged_opps,
        "news": merged_news,
        "events": merged_events,
        "latest": latest,
        "collected": collected_counts,
    }
