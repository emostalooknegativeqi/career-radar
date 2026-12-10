"""Armazenamento em JSON (repositório GitHub como fonte central).

Arquivos:
- data/latest.json
- data/metadata.json
- data/history/AAAA-MM-DD.json
- data/opportunities/opportunities.json
- data/posts/posts.json (preservado; gerado externamente quando aplicável)
"""
from __future__ import annotations

import json
from datetime import date, datetime, timezone
from pathlib import Path


def _write_json(path: Path, payload) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(payload, ensure_ascii=False, indent=2) + "\n"
    path.write_text(text, encoding="utf-8")


def save_run(data_dir: Path, opportunities: list[dict], news: list[dict] | None = None, events: list[dict] | None = None) -> None:
    today = date.today().isoformat()
    now_utc = datetime.now(timezone.utc).isoformat()

    opp_path = data_dir / "opportunities" / "opportunities.json"
    _write_json(opp_path, opportunities)

    if news is not None:
        _write_json(data_dir / "news.json", news)
    if events is not None:
        _write_json(data_dir / "events.json", events)

    active = [o for o in opportunities if o.get("status") not in ("expirada", "indisponível")]
    top = sorted(active, key=lambda o: o.get("compatibilityScore", 0), reverse=True)[:5]

    latest = {
        "lastUpdated": now_utc,
        "nextResearchSchedule": f"{today}T08:17:00-03:00",
        "newJobs": len(active),
        "newSuggestedPosts": 0,
        "newsRecent": (news or [])[:5],
        "eventsUpcoming": (events or [])[:5],
        "topCompatibilityOpportunities": top,
        "favorites": [],
    }
    _write_json(data_dir / "latest.json", latest)

    history_payload = {
        "date": today,
        "researchExecuted": True,
        "newJobsFound": len(opportunities),
        "newNewsFound": len(news or []),
        "newEventsFound": len(events or []),
        "newPostsSuggested": 0,
        "executedAt": now_utc,
    }
    _write_json(data_dir / "history" / f"{today}.json", history_payload)

    metadata_path = data_dir / "metadata.json"
    if not metadata_path.exists():
        _write_json(
            metadata_path,
            {
                "repoOwner": "",
                "repoName": "",
                "branch": "main",
                "workflowName": "daily-research.yml",
                "permissions": {"contentsRead": True, "actionsWrite": True},
                "createdAt": now_utc,
            },
        )
