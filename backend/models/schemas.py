"""Modelos de dados do Career Radar (backend).

Cada resultado possui identificador único, título, categoria, fonte, URL original,
data de publicação, data de descoberta, resumo, status e relevância.
Data de descoberta != data de publicação.
"""
from __future__ import annotations

from dataclasses import dataclass, field, asdict
from typing import Any


@dataclass
class CollectedItem:
    """Item genérico coletado (vaga, notícia, evento ou oportunidade acadêmica)."""
    id: str
    title: str
    category: str  # job | news | event | academic
    source: str
    url: str
    published_date: str | None  # AAAA-MM-DD (pode ser None se a fonte não informar)
    discovered_date: str  # AAAA-MM-DD (hoje, America/Sao_Paulo)
    summary: str | None = None
    status: str = "nova"  # nova | expirada | indisponível
    relevance: str = "média"  # alta | média | baixa

    # Campos específicos de vagas (preenchidos quando aplicável)
    organization: str | None = None
    location: str | None = None
    mode: str | None = None  # remoto | presencial | hibrido | freelancer
    salary: str | None = None
    requirements: list[str] = field(default_factory=list)
    education_required: str | None = None
    deadline: str | None = None
    compatibility_score: float = 0.0  # 0.0 – 5.0 (ver processors/classify.py)
    compatibility_justification: list[str] = field(default_factory=list)
    skills_to_develop: list[str] = field(default_factory=list)
    event_date: str | None = None  # AAAA-MM-DD inicial do evento, quando a fonte informa

    def to_dict(self) -> dict[str, Any]:
        d = asdict(self)
        # Normaliza chaves para o formato esperado pelo app (camelCase onde aplicável)
        return {
            "id": d["id"],
            "title": d["title"],
            "organization": d["organization"],
            "url": d["url"],
            "category": d["category"],
            "publishedDate": d["published_date"],
            "discoveredDate": d["discovered_date"],
            "location": d["location"],
            "mode": d["mode"],
            "salary": d["salary"],
            "description": d["summary"],
            "requirements": d["requirements"],
            "educationRequired": d["education_required"],
            "applicationDeadline": d["deadline"],
            "linkToApply": d["url"],
            "compatibilityScore": d["compatibility_score"],
            "compatibilityJustification": d["compatibility_justification"],
            "skillsToDevelop": d["skills_to_develop"],
            "status": d["status"],
            "saved": False,
            "applied": False,
        }
