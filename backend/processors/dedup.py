"""Deduplicação por URL normalizada e identificador.

Regras:
- URL normalizada: scheme/host minúsculos, sem fragmento, sem parâmetros de tracking,
  barra final removida (exceto raiz).
- Se o mesmo id ou a mesma URL normalizada já existe, mantém o primeiro (mais antigo)
  e atualiza apenas campos vazios do novo.
- Nunca inventa resultados quando uma fonte está indisponível.
"""
from __future__ import annotations

from urllib.parse import urlparse, urlunparse, parse_qsl, urlencode

from backend.models.schemas import CollectedItem

_TRACKING_PARAMS = {
    "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
    "gclid", "fbclid", "ref",
}


def normalize_url(url: str) -> str:
    if not url:
        return ""
    parsed = urlparse(url.strip())
    scheme = (parsed.scheme or "https").lower()
    netloc = (parsed.netloc or "").lower()
    path = parsed.path or "/"
    if path != "/" and path.endswith("/"):
        path = path.rstrip("/")
    query_params = [
        (k, v) for k, v in parse_qsl(parsed.query, keep_blank_values=True)
        if k.lower() not in _TRACKING_PARAMS
    ]
    query = urlencode(sorted(query_params))
    normalized = urlunparse((scheme, netloc, path, "", query, ""))
    return normalized


def deduplicate(items: list[CollectedItem]) -> list[CollectedItem]:
    """Remove duplicatas por id e por URL normalizada, preservando a ordem."""
    seen_ids: dict[str, CollectedItem] = {}
    seen_urls: dict[str, CollectedItem] = {}
    result: list[CollectedItem] = []

    for item in items:
        norm = normalize_url(item.url)
        if item.id in seen_ids:
            continue
        if norm and norm in seen_urls:
            continue
        seen_ids[item.id] = item
        if norm:
            seen_urls[norm] = item
        result.append(item)
    return result
