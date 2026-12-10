"""Orquestrador da pesquisa diária (GitHub Actions).

Uso:
    python -m backend.collectors.run_all --data-dir data [--force=true|false]

Passos: coletores independentes -> classificação -> deduplicação -> armazenamento JSON.
Se uma fonte falhar, as demais continuam. Nunca inventa resultados.
O armazenamento mescla com os dados existentes (ver storage/json_store.py):
uma coleta vazia ou parcial nunca apaga vagas/notícias/eventos já curados.
Sem dependência de API paga de IA. Geração de textos é etapa externa/opcional
e não é simulada aqui.
"""
from __future__ import annotations

import argparse
from datetime import date
from pathlib import Path

from backend.collectors.abralic import AbralicCollector
from backend.collectors.iic_events import IicEventsCollector
from backend.collectors.publishnews import PublishNewsCollector
from backend.collectors.rss_collector import RssCollector
from backend.processors.classify import classify_compatibility
from backend.processors.dedup import deduplicate
from backend.storage.json_store import save_run


def main() -> int:
    parser = argparse.ArgumentParser(description="Career Radar — pesquisa diária")
    parser.add_argument("--data-dir", default="data")
    parser.add_argument("--force", default="false")
    args = parser.parse_args()

    if args.force:
        # A coleta sempre consulta as fontes ao vivo; --force é aceito por
        # compatibilidade com o workflow e não altera o comportamento.
        print(f"[run_all] --force={args.force} (registrado; a coleta sempre consulta as fontes)")

    data_dir = Path(args.data_dir)
    today = date.today()

    collectors = [PublishNewsCollector(), RssCollector(), IicEventsCollector(), AbralicCollector()]
    collected = []
    for collector in collectors:
        try:
            items = collector.collect()
            print(f"[run_all] {collector.name}: {len(items)} item(ns)")
            collected.extend(items)
        except Exception as exc:  # noqa: BLE001 — uma fonte caída não derruba a pipeline
            print(f"[run_all] {collector.name} falhou: {exc}")

    # Normalização implícita nos coletores + classificação explícita
    jobs = [i for i in collected if i.category == "job"]
    classified = [classify_compatibility(i, today) for i in jobs]
    deduped = deduplicate(classified)

    news_items = [i for i in collected if i.category == "news"]
    event_items = [i for i in collected if i.category in ("event", "academic")]

    opportunities = [i.to_dict() for i in deduped]
    news = [
        {
            "id": i.id,
            "title": i.title,
            "source": i.source,
            "url": i.url,
            "publishedDate": i.published_date,
            "discoveredDate": i.discovered_date,
            "summary": i.summary,
            "relevance": i.relevance,
            "saved": False,
        }
        for i in deduplicate(news_items)
    ]
    events = [
        {
            "id": i.id,
            "title": i.title,
            "source": i.source,
            "url": i.url,
            "publishedDate": i.published_date,
            "discoveredDate": i.discovered_date,
            "eventDate": i.event_date,
            "deadline": None,
            "location": None,
            "summary": i.summary,
            "relevance": i.relevance,
            "saved": False,
        }
        for i in deduplicate(event_items)
    ]

    result = save_run(data_dir, opportunities, news=news, events=events)
    total_opps = len(result["opportunities"])
    print(
        f"[run_all] concluído: {len(opportunities)} oportunidade(s) coletada(s) "
        f"({total_opps} no total com a curadoria), {len(news)} notícia(s), "
        f"{len(events)} evento(s) -> {data_dir}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
