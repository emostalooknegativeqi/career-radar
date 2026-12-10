"""Coletor RSS/Atom genérico (fontes oficiais com feed público).

Adicione URLs de feeds em FEEDS. Se um feed falhar, os demais continuam.
Nunca inventa itens.
"""
from __future__ import annotations

import hashlib
import re

import feedparser

from backend.collectors.base import BaseCollector
from backend.models.schemas import CollectedItem

# Feeds públicos verificáveis (ajuste conforme disponibilidade/robots).
# Mantidos vazios por padrão para não assumir endpoints instáveis;
# o PublishNews (HTML público) é a fonte primária ativa.
FEEDS: list[tuple[str, str, str]] = [
    # (url_do_feed, nome_da_fonte, categoria)
    # ("https://<fonte-oficial>/feed", "Fonte Oficial", "news"),
]


def _stable_id(url: str, source: str) -> str:
    slug = re.sub(r"[^a-zA-Z0-9\-]", "-", url.rstrip("/").split("/")[-1]).strip("-").lower()[:50] or "item"
    suffix = hashlib.sha1(url.encode("utf-8")).hexdigest()[:8]
    prefix = re.sub(r"[^a-z0-9\-]", "", source.lower().replace(" ", "-"))[:20] or "feed"
    return f"{prefix}-{slug}-{suffix}"


class RssCollector(BaseCollector):
    name = "rss"

    def collect(self) -> list[CollectedItem]:
        items: list[CollectedItem] = []
        for feed_url, source_name, category in FEEDS:
            try:
                parsed = feedparser.parse(feed_url)
            except Exception as exc:  # noqa: BLE001
                print(f"[collector:rss] falha ao ler {feed_url}: {exc}")
                continue
            if getattr(parsed, "bozo", False) and not parsed.entries:
                print(f"[collector:rss] feed indisponível: {feed_url}")
                continue
            for entry in parsed.entries[:30]:
                link = entry.get("link", "")
                title = entry.get("title", "").strip()
                if not link or not title:
                    continue
                pub = None
                published = entry.get("published_parsed") or entry.get("updated_parsed")
                if published:
                    pub = f"{published.tm_year:04d}-{published.tm_mon:02d}-{published.tm_mday:02d}"
                summary = (entry.get("summary") or "").strip() or None
                items.append(
                    CollectedItem(
                        id=_stable_id(link, source_name),
                        title=title,
                        category=category,
                        source=source_name,
                        url=link,
                        published_date=pub,
                        discovered_date=self.today_sp(),
                        summary=summary[:500] if summary else None,
                    )
                )
        return items
