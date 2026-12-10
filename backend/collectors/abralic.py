"""Coletor ABRALIC — página inicial pública (sem login, sem RSS público).

Página oficial: https://abralic.org.br/
Cada notícia é um bloco .content-inner com h1.post-title, data em
.post-meta ("02/12/2026") e o texto em .post-content. A home não expõe
permalinks por post: quando o bloco não tem link próprio, usa-se a URL
da home com ?post=<slug> (resolve a mesma página; não é permalink).
Datas/títulos só entram se estiverem no HTML. Falha -> [] com registro.
"""
from __future__ import annotations

import hashlib
import re
import unicodedata

from bs4 import BeautifulSoup

from backend.collectors.base import BaseCollector
from backend.models.schemas import CollectedItem

BASE = "https://abralic.org.br"
HOME_URL = f"{BASE}/"


def _stable_id(url: str, title: str) -> str:
    slug = re.sub(r"[^a-z0-9\-]", "-", title.lower())[:40].strip("-") or "abralic"
    suffix = hashlib.sha1(url.encode("utf-8")).hexdigest()[:8]
    return f"abralic-{slug}-{suffix}"


def _slug(title: str) -> str:
    norm = unicodedata.normalize("NFKD", title).encode("ascii", "ignore").decode("ascii")
    return re.sub(r"[^a-z0-9]+", "-", norm.lower()).strip("-")[:60] or "post"


def _parse_date_br(text: str) -> str | None:
    m = re.search(r"(\d{2})/(\d{2})/(\d{4})", text)
    if m:
        d, mo, y = m.groups()
        return f"{y}-{mo}-{d}"
    return None


def parse_home(html: str, discovered: str) -> list[CollectedItem]:
    """Parser puro (testável offline) dos blocos de notícia da home."""
    items: list[CollectedItem] = []
    seen_ids: set[str] = set()
    soup = BeautifulSoup(html, "lxml")
    for block in soup.select(".content-inner"):
        title_el = block.select_one("h1.post-title")
        if title_el is None:
            continue
        title = title_el.get_text(" ", strip=True)
        if len(title) < 8:
            continue
        meta = block.select_one(".post-meta")
        published = _parse_date_br(meta.get_text(" ", strip=True)) if meta else None

        content = block.select_one(".post-content")
        summary = None
        url = f"{HOME_URL}?post={_slug(title)}"
        if content is not None:
            for p in content.find_all("p"):
                text = p.get_text(" ", strip=True)
                if text:
                    summary = text[:400]
                    break
            for a in content.find_all("a", href=True):
                href = a["href"].strip()
                if href.startswith("http"):
                    url = href
                    break
                if href.startswith("./") and len(href) > 2:
                    url = BASE + "/" + href[2:]
                    break

        item_id = _stable_id(url, title)
        if item_id in seen_ids:
            continue
        seen_ids.add(item_id)
        items.append(
            CollectedItem(
                id=item_id,
                title=title,
                category="news",
                source="ABRALIC",
                url=url,
                published_date=published,
                discovered_date=discovered,
                summary=summary,
                relevance="média",
            )
        )
        if len(items) >= 15:
            break
    return items


class AbralicCollector(BaseCollector):
    name = "abralic"

    def collect(self) -> list[CollectedItem]:
        html = self.fetch_text(HOME_URL)
        if not html:
            return []
        return parse_home(html, self.today_sp())
