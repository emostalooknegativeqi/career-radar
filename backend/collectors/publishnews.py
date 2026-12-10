"""Coletor PublishNews — Empregos/Estágios (páginas públicas, sem login).

Fonte primária do projeto original (research/sources.md).
Se a página mudar ou bloquear, retorna lista vazia e registra no log.
Nunca inventa vagas.
"""
from __future__ import annotations

import hashlib
import re
from datetime import datetime

from bs4 import BeautifulSoup

from backend.collectors.base import BaseCollector
from backend.models.schemas import CollectedItem

BASE = "https://www.publishnews.com.br"
LIST_URL = f"{BASE}/empregos/"
STAGE_URL = f"{BASE}/empregos/?area=estagios"


def _stable_id(url: str) -> str:
    slug = url.rstrip("/").split("/")[-1]
    slug = re.sub(r"[^a-zA-Z0-9\-]", "-", slug).strip("-").lower()[:60] or "publishnews"
    suffix = hashlib.sha1(url.encode("utf-8")).hexdigest()[:8]
    return f"publishnews-{slug}-{suffix}"


def _parse_date_br(text: str) -> str | None:
    """Converte '27/10/2026' ou '27 de outubro de 2026' simples para AAAA-MM-DD quando possível."""
    m = re.search(r"(\d{2})/(\d{2})/(\d{4})", text)
    if m:
        d, mo, y = m.groups()
        return f"{y}-{mo}-{d}"
    return None


class PublishNewsCollector(BaseCollector):
    name = "publishnews"

    def collect(self) -> list[CollectedItem]:
        items: list[CollectedItem] = []
        for url in (LIST_URL, STAGE_URL):
            html = self.fetch_text(url)
            if not html:
                continue
            soup = BeautifulSoup(html, "lxml")
            for a in soup.select("a[href*='/emprego/']"):
                href = a.get("href", "")
                title = a.get_text(" ", strip=True)
                if not href or len(title) < 8:
                    continue
                full_url = href if href.startswith("http") else BASE + href
                if full_url in {i.url for i in items}:
                    continue
                card_text = a.parent.get_text(" ", strip=True) if a.parent else title
                pub = _parse_date_br(card_text)
                items.append(
                    CollectedItem(
                        id=_stable_id(full_url),
                        title=title,
                        category="job",
                        source="PublishNews Empregos",
                        url=full_url,
                        published_date=pub,
                        discovered_date=self.today_sp(),
                        summary=card_text[:400] if card_text else None,
                    )
                )
            # Limite cortês por execução
            if len(items) >= 40:
                break
        return items
