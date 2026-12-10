"""Base para coletores independentes.

Regras:
- Preferir fontes oficiais e feeds RSS/Atom públicos.
- Respeitar robots/limites; usar User-Agent identificável; timeout curto.
- Se a fonte estiver indisponível, registrar e seguir — nunca inventar resultados.
- Proibido: login automatizado no LinkedIn, scraping de perfis, automação de interações.
"""
from __future__ import annotations

import time
from abc import ABC, abstractmethod
from datetime import datetime, timedelta, timezone

import requests

from backend.models.schemas import CollectedItem

USER_AGENT = "CareerRadar/1.0 (+https://github.com/)"
TIMEOUT = 15


class BaseCollector(ABC):
    name: str = "base"

    def today_sp(self) -> str:
        # America/Sao_Paulo está em UTC-3 desde o fim do horário de verão (2019).
        return datetime.now(timezone(timedelta(hours=-3))).date().isoformat()

    @abstractmethod
    def collect(self) -> list[CollectedItem]:
        """Retorna itens coletados (ou lista vazia se a fonte estiver indisponível)."""
        raise NotImplementedError

    def fetch_text(self, url: str) -> str | None:
        try:
            resp = requests.get(url, headers={"User-Agent": USER_AGENT}, timeout=TIMEOUT)
            if resp.status_code != 200:
                print(f"[collector:{self.name}] HTTP {resp.status_code} em {url} — ignorando")
                return None
            return resp.text
        except Exception as exc:  # noqa: BLE001 — coletor nunca deve derrubar a pipeline
            print(f"[collector:{self.name}] erro ao acessar {url}: {exc}")
            return None
        finally:
            time.sleep(0.5)  # cortesia mínima entre requisições
