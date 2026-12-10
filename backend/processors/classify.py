"""Classificação e cálculo de compatibilidade com critérios explícitos.

Critérios (0–5), conforme networking/opportunities.md do projeto original:
1. Função — editorial, revisão, tradução, ensino ou adjacente ao livro.
2. Entrada — aceita estudante, início de carreira ou formação em curso.
3. Lugar — remoto ou São Paulo capital; híbrido fora da capital perde ponto.
4. Prazo — publicada há menos de 30 dias.
5. Ferramenta — rotina/ferramenta que o titular já domina.

Perfil (knowledge/professional-profile.md):
- Letras USP (PT/IT) em curso, 4º semestre; estágio no Instituto Cervantes desde 2025.
- Prioridade 1: editorial/revisão/preparação. 2: pesquisa acadêmica. 3: docência. 4: tradução/instituições.
- Preferência remoto; presencial só na capital. Sem experiência editorial formal (não inventar).
- Idiomas: PT nativo; ES leitura/escrita boa (oral em desenvolvimento); IT leitura parcial; EN B1.
"""
from __future__ import annotations

import re
from datetime import date

from backend.models.schemas import CollectedItem

_EDITORIAL_KEYWORDS = [
    "editor", "edição", "revisor", "revisão", "preparação de originais",
    "produção editorial", "projetos editoriais", "cotejo",
]
_ACADEMIC_KEYWORDS = ["pesquisa", "iniciação científica", "bolsa", "monitoria", "pós-graduação"]
_EDUCATION_KEYWORDS = ["docência", "professor", "ensino", "coordenação pedagógica"]
_TRANSLATION_KEYWORDS = ["tradução", "tradutor"]
_STUDENT_MARKERS = ["estágio", "estagio", "júnior", "junior", "trainee", "cursando", "aprendiz"]


def _parse_date(value: str | None) -> date | None:
    if not value:
        return None
    try:
        return date.fromisoformat(value[:10])
    except ValueError:
        return None


def classify_compatibility(item: CollectedItem, today: date) -> CollectedItem:
    """Calcula compatibility_score (0–5) e justificativa explícita, sem inventar dados."""
    text = f"{item.title} {' '.join(item.requirements)} {item.summary or ''}".lower()
    score = 0.0
    just: list[str] = []
    skills: list[str] = []

    # 1) Função
    if any(k in text for k in _EDITORIAL_KEYWORDS):
        score += 1.0
        just.append("Função (1) — atividade editorial (revisão/preparação/produção).")
    elif any(k in text for k in _TRANSLATION_KEYWORDS):
        score += 0.5
        just.append("Função (0,5) — tradução/instituição cultural (prioridade 4).")
    elif any(k in text for k in _ACADEMIC_KEYWORDS):
        score += 0.5
        just.append("Função (0,5) — pesquisa acadêmica (prioridade 2).")
    elif any(k in text for k in _EDUCATION_KEYWORDS):
        score += 0.5
        just.append("Função (0,5) — docência/educação (prioridade 3).")
    else:
        just.append("Função (0) — sem correspondência editorial/acadêmica declarada.")

    # 2) Entrada
    if any(m in text for m in _STUDENT_MARKERS):
        score += 1.0
        just.append("Entrada (1) — estágio/júnior compatível com formação em curso.")
    elif "formação em letras" in text and "cursando" in text:
        score += 0.5
        just.append("Entrada (0,5) — menciona Letras; confirmar se aceita cursando.")
    else:
        just.append("Entrada (0) — não indica abertura explícita a estudante.")

    # 3) Lugar
    mode = (item.mode or "").lower()
    loc = (item.location or "").lower()
    if "remoto" in mode or "freelancer" in mode:
        score += 1.0
        just.append("Lugar (1) — remoto (preferência declarada).")
    elif "são paulo" in loc or "sao paulo" in loc or "sp" == loc.strip():
        score += 1.0
        just.append("Lugar (1) — presencial em São Paulo capital.")
    elif "hibrid" in mode and ("são paulo" in loc or "capital" in loc):
        score += 0.5
        just.append("Lugar (0,5) — híbrido na capital.")
    elif "hibrid" in mode:
        score += 0.5
        just.append("Lugar (0,5) — híbrido fora da capital; avaliar deslocamento.")
        skills.append("Avaliar deslocamento para o local híbrido")
    else:
        just.append("Lugar (0) — fora do alcance remoto/capital declarado.")

    # 4) Prazo (data de publicação, nunca a de descoberta)
    pub = _parse_date(item.published_date)
    if pub is not None:
        age_days = (today - pub).days
        if 0 <= age_days < 30:
            score += 1.0
            just.append(f"Prazo (1) — publicada há {age_days} dia(s).")
        elif pub > today:
            score += 0.5
            just.append("Prazo (0,5) — data futura na fonte; confirmar.")
        else:
            score += 0.5
            just.append(f"Prazo (0,5) — publicada há {age_days} dia(s); confirmar vigência.")
    else:
        just.append("Prazo (0,5) — data de publicação não informada pela fonte.")

    # 5) Ferramenta
    tool_markers = ["excel", "office", "salesforce", "norma", "preparação", "revisão"]
    matched = [t for t in tool_markers if t in text]
    if matched:
        score += 1.0 if len(matched) >= 2 else 0.5
        just.append(f"Ferramenta ({'1' if len(matched) >= 2 else '0,5'}) — relação com: {', '.join(matched)}.")
    else:
        just.append("Ferramenta (0) — sem rotina/ferramenta já dominada identificada.")

    # Idiomas: não inventar fluência
    if "espanhol" in text and ("avançado" in text or "fluente" in text):
        just.append("Idioma — anúncio pede espanhol avançado oral; perfil: leitura/escrita boa, oralidade em desenvolvimento.")
        skills.append("Espanhol oral para reuniões")
    if "italiano" in text and ("fluente" in text or "domínio" in text):
        just.append("Idioma — anúncio pede italiano fluente; perfil: leitura parcial com apoio (não afirmar fluência).")
        skills.append("Italiano produtivo (hoje limitado)")

    item.compatibility_score = round(max(0.0, min(5.0, score)) * 2) / 2  # passos de 0,5
    item.compatibility_justification = just
    if not skills:
        skills.append("Confirmar vigência da vaga antes de se candidatar")
    item.skills_to_develop = skills
    return item
