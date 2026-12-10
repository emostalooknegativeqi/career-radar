"""Coletor IIC São Paulo — agenda pública de eventos (sem login).

Página oficial: https://iicsanpaolo.esteri.it/pt/gli_eventi/
Os cartões trazem título (p.h5.card-title a), resumo (.card-text) e o
intervalo de datas em texto abreviado em português ("Sex Dez 11 2026").
A data de publicação do cartão não é exibida: published_date fica None
(nunca inventada). Se a página bloquear ou mudar, retorna [] e registra.
"""
from __future__ import annotations

import hashlib
import re

from bs4 import BeautifulSoup

from backend.collectors.base import BaseCollector
from backend.models.schemas import CollectedItem

BASE = "https://iicsanpaolo.esteri.it"
AGENDA_URL = f"{BASE}/pt/gli_eventi/"

_MESES_ABREV_PT = {
    "jan": 1, "fev": 2, "mar": 3, "abr": 4, "mai": 5, "jun": 6,
    "jul": 7, "ago": 8, "set": 9, "out": 10, "nov": 11, "dez": 12,
}
_DATE_RE = re.compile(r"\b(jan|fev|mar|abr|mai|jun|jul|ago|set|out|nov|dez)\b\.?\s+(\d{1,2})\s+(\d{4})", re.IGNORECASE)


def _stable_id(url: str) -> str:
    slug = re.sub(r"[^a-zA-Z0-9\-]", "-", url.rstrip("/").split("/")[-1]).strip("-").lower()[:50] or "iic"
    suffix = hashlib.sha1(url.encode("utf-8")).hexdigest()[:8]
    return f"iic-{slug}-{suffix}"


def parse_pt_abbrev_dates(text: str) -> list[str]:
    """'Sex Dez 11 2026 Sáb Fev 27 2027' -> ['2026-12-11', '2027-02-27'] (sem duplicar)."""
    out: list[str] = []
    for mes_nome, dia, ano in _DATE_RE.findall(text):
        mes = _MESES_ABREV_PT.get(mes_nome.lower())
        if not mes:
            continue
        iso = f"{ano}-{mes:02d}-{int(dia):02d}"
        if iso not in out:
            out.append(iso)
    return out


def parse_agenda(html: str, discovered: str) -> list[CollectedItem]:
    """Parser puro (testável offline) dos cartões da agenda do IIC-SP."""
    items: list[CollectedItem] = []
    seen: set[str] = set()
    soup = BeautifulSoup(html, "lxml")
    for a in soup.select("p.card-title a[href], .card-title a[href]"):
        href = a.get("href", "")
        title = a.get_text(" ", strip=True)
        if not href or len(title) < 8:
            continue
        full_url = href if href.startswith("http") else BASE + href
        if full_url in seen:
            continue
        seen.add(full_url)
        card = a.find_parent(class_="card") or a.parent
        summary = None
        event_date = None
        if card is not None:
            text_el = card.select_one(".card-text")
            if text_el:
                summary = text_el.get_text(" ", strip=True)[:400] or None
            dates = parse_pt_abbrev_dates(card.get_text(" ", strip=True))
            if dates:
                event_date = dates[0]
        items.append(
            CollectedItem(
                id=_stable_id(full_url),
                title=title,
                category="event",
                source="IIC São Paulo — Agenda",
                url=full_url,
                published_date=None,
                discovered_date=discovered,
                summary=summary,
                relevance="alta",
                event_date=event_date,
            )
        )
        if len(items) >= 20:
            break
    return items


class IicEventsCollector(BaseCollector):
    name = "iic-sp"

    def collect(self) -> list[CollectedItem]:
        html = self.fetch_text(AGENDA_URL)
        if not html:
            return []
        return parse_agenda(html, self.today_sp())
