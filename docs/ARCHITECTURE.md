# Arquitetura — Career Radar

## Visão geral

```
GitHub Actions (daily-research.yml, 08h17 SP + manual)
        │  Python: coletores → classificação → deduplicação → JSON
        ▼
Repositório privado (data/latest.json, metadata.json, history/, opportunities/, posts/)
        ▲                              │
        │  REST API (leitura + dispatch, token Keystore)   │ Android Build (APK debug)
        └──────────────────────────────────────────────────┘
                        App Android (Compose + Room, offline-first)
```

Sem Firebase/Supabase, sem servidor contínuo, sem API paga de IA.

## Componentes

### Backend Python (`backend/`)

- `collectors/base.py` — base com User-Agent identificável, timeout e cortesia; fonte indisponível → lista vazia (nunca inventa).
- `collectors/publishnews.py` — vagas/estágios públicos do PublishNews (HTML, sem login).
- `collectors/rss_collector.py` — RSS/Atom genérico (adicione feeds oficiais em `FEEDS`).
- `collectors/run_all.py` — orquestra coleta → classificação → deduplicação → JSON.
- `processors/dedup.py` — URL normalizada (sem tracking/fragmento) + id; preserva ordem.
- `processors/classify.py` — compatibilidade 0–5 com critérios explícitos (função, entrada, lugar, prazo, ferramenta) a partir de `knowledge/` e `networking/opportunities.md`. Data de publicação ≠ data de descoberta.
- `storage/json_store.py` — grava `latest.json`, `metadata.json`, `history/AAAA-MM-DD.json`, `opportunities/opportunities.json`.

Proibido por projeto: login/scraping no LinkedIn, automação de interações, publicação automática. Publicações sugeridas são textos para cópia/aprovação manual (voz em 1ª pessoa de `content/drafts/`).

### Android (`android/`)

- Kotlin + Jetpack Compose (Material 3, tema claro/escuro), Navigation Compose com barra inferior.
- Telas: Início, Vagas (filtros), Publicações (status, copiar/compartilhar/marcar publicada), Notícias, Eventos, Histórico, Favoritos, Configuração.
- **Room** para offline: vagas, notícias, eventos e publicações; favoritos/candidaturas persistem entre sincronizações.
- **Retrofit + OkHttp + kotlinx.serialization** para GitHub REST API; interceptor injeta `Authorization: Bearer <token>` sem logar.
- **Android Keystore** via `EncryptedSharedPreferences` (`SecretManager`): token nunca em JSON/logs; substituir/apagar permitido.
- **Sincronizar** ≠ **Pesquisar agora**: sincronizar baixa JSON existente; pesquisar dispara `workflow_dispatch` e faz polling do run antes de afirmar conclusão.

### GitHub Actions (`.github/workflows/`)

- `daily-research.yml` — cron 08h17 SP + `workflow_dispatch`; `contents: write` apenas aqui; commit só com mudança.
- `android-build.yml` — JDK 17 + Android SDK; testes; `assembleDebug`; artefato `career-radar-debug` (release assinada futura via secrets, sem chaves no repo).

## Modelo de dados

Cada resultado: id único, título, categoria, fonte, URL original, publicação, descoberta, resumo, status, relevância (+ campos de vaga: organização, modalidade, local, remuneração, requisitos, formação, prazo, link, compatibilidade com justificativa e competências).

## Segurança

- Repositório privado; PAT fine-grained restrito (Contents read-only; Actions read/write).
- Apenas o workflow escreve arquivos (`GITHUB_TOKEN` mínimo).
- App sem permissão de escrita de conteúdo; token somente no Keystore do aparelho.

## Limitações conhecidas

- Coletores dependem de páginas/feeds públicos; mudanças de layout podem esvaziar uma fonte (registrado, sem invenção).
- `websearch` do ambiente local está desligado (HTTP 402); o backend usa apenas fontes oficiais acessíveis sem credencial.
- APK debug é para instalação pessoal; release na Play Store exigiria assinatura e políticas próprias.
