"""Coletor PublishNews — Empregos/Estágios (páginas públicas, sem login).

Fonte primária do projeto original (research/sources.md).
Se a página mudar ou bloquear, retorna lista vazia e registra no log.
Nunca inventa vagas: organização, local, modalidade e remuneração só são
preenchidos quando aparecem no texto do cartão; caso contrário ficam None.
"""
from __future__ import annotations

import hashlib
import re

from bs4 import BeautifulSoup

from backend.collectors.base import BaseCollector
from backend.models.schemas import CollectedItem

BASE = "https://www.publishnews.com.br"
LIST_URL = f"{BASE}/empregos/"
STAGE_URL = f"{BASE}/empregos/?area=estagios"

_MESES_PT = {
    "janeiro": 1, "fevereiro": 2, "março": 3, "marco": 3, "abril": 4,
    "maio": 5, "junho": 6, "julho": 7, "agosto": 8, "setembro": 9,
    "outubro": 10, "novembro": 11, "dezembro": 12,
}


def _stable_id(url: str) -> str:
    slug = url.rstrip("/").split("/")[-1]
    slug = re.sub(r"[^a-zA-Z0-9\-]", "-", slug).strip("-").lower()[:60] or "publishnews"
    suffix = hashlib.sha1(url.encode("utf-8")).hexdigest()[:8]
    return f"publishnews-{slug}-{suffix}"


def _parse_date_br(text: str) -> str | None:
    """Converte '27/10/2026' ou '27 de outubro de 2026' para AAAA-MM-DD quando possível."""
    m = re.search(r"(\d{2})/(\d{2})/(\d{4})", text)
    if m:
        d, mo, y = m.groups()
        return f"{y}-{mo}-{d}"
    m = re.search(r"(\d{1,2})\s+de\s+([a-zç]+)\s+de\s+(\d{4})", text.lower())
    if m:
        dia, mes_nome, ano = m.groups()
        mes = _MESES_PT.get(mes_nome)
        if mes:
            return f"{ano}-{mes:02d}-{int(dia):02d}"
    return None


def extract_organization(title: str) -> str | None:
    """'Manole contrata estágio em projetos editoriais' -> 'Manole'. Sem o padrão, None."""
    m = re.match(r"^([A-ZÀ-Ú][^,;:]{1,60}?)\s+(?:contrata|busca|procura|abre vaga)", title)
    if m:
        return m.group(1).strip()
    return None


def extract_mode(text: str) -> str | None:
    low = text.lower()
    if "remoto" in low:
        return "remoto"
    if "híbrido" in low or "hibrido" in low:
        return "hibrido"
    if "presencial" in low:
        return "presencial"
    if "freelancer" in low or "freela" in low:
        return "freelancer"
    return None


def extract_location(text: str) -> str | None:
    # Só locais que aparecem literalmente no cartão; evita inventar capital.
    padroes = [
        r"(São Paulo\s*\(?SP\)?)", r"(Barueri\s*\(?SP\)?)", r"(Osasco\s*\(?SP\)?)",
        r"(Guarulhos\s*\(?SP\)?)", r"(Belo Horizonte\s*\(?MG\)?)",
        r"(Rio de Janeiro\s*\(?RJ\)?)", r"(Porto Alegre\s*\(?RS\)?)",
        r"(Curitiba\s*\(?PR\)?)", r"(Brasília\s*\(?DF\)?)",
    ]
    for p in padroes:
        m = re.search(p, text, flags=re.IGNORECASE)
        if m:
            return m.group(1).strip()
    return None


def extract_salary(text: str) -> str | None:
    m = re.search(r"R\$\s*[\d\.,]+(?:\s*(?:-|a)\s*(?:R\$\s*)?[\d\.,]+)?", text)
    if m:
        return re.sub(r"\s+", " ", m.group(0)).strip()
    return None


def parse_listing(html: str, discovered: str) -> list[CollectedItem]:
    """Parser puro (testável offline) da listagem pública de empregos."""
    items: list[CollectedItem] = []
    soup = BeautifulSoup(html, "lxml")
    for a in soup.select("a[href*='/emprego/']"):
        href = a.get("href", "")
        title = a.get_text(" ", strip=True)
        if not href or len(title) < 8:
            continue
        full_url = href if href.startswith("http") else BASE + href
        if full_url in {i.url for i in items}:
            continue
        # Sobe até 3 níveis para achar o cartão (data/local costumam estar fora do <a>).
        card = a
        for _ in range(3):
            if card.parent is None:
                break
            card = card.parent
        card_text = card.get_text(" ", strip=True) if card else title
        items.append(
            CollectedItem(
                id=_stable_id(full_url),
                title=title,
                category="job",
                source="PublishNews Empregos",
                url=full_url,
                published_date=_parse_date_br(card_text),
                discovered_date=discovered,
                summary=card_text[:400] if card_text else None,
                organization=extract_organization(title),
                location=extract_location(card_text),
                mode=extract_mode(f"{title} {card_text}"),
                salary=extract_salary(card_text),
            )
        )
        if len(items) >= 40:
            break
    return items


class PublishNewsCollector(BaseCollector):
    name = "publishnews"

    def collect(self) -> list[CollectedItem]:
        items: list[CollectedItem] = []
        seen: set[str] = set()
        for url in (LIST_URL, STAGE_URL):
            html = self.fetch_text(url)
            if not html:
                continue
            for item in parse_listing(html, self.today_sp()):
                if item.url in seen:
                    continue
                seen.add(item.url)
                items.append(item)
            if len(items) >= 40:
                break
        return items
