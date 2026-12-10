# LinkedIn Manager — Academic & Professional Branding

Assessor local de comunicação profissional para Cauã Santana de Souza, graduando em Letras (FFLCH-USP).

Não é um bot. O projeto escreve, revisa, pesquisa e organiza. Quem publica é você, manualmente, no LinkedIn.

## O que existe aqui

| Pasta | Função |
|---|---|
| `knowledge/` | Fatos verificados sobre você. É a única fonte permitida para textos em primeira pessoa |
| `agents/` | Seis subagentes especializados (pesquisa, estratégia, redação, networking, carreira, revisão) |
| `content/` | Rascunhos, aprovados, publicados e calendário editorial |
| `networking/` | Instituições, profissionais, interações e oportunidades |
| `research/` | Fontes, notícias e eventos com data e URL |
| `reports/` | Relatórios diário, semanal e mensal |
| `scripts/` | Automação local em PowerShell |
| `templates/` | Modelos de relatório, post e análise de comentário |

## Como usar

O projeto roda no OpenCode. Abra o terminal nesta pasta e inicie o OpenCode:

```powershell
cd C:\Users\kamik\Documents\career-radar
opencode
```

Pedidos típicos:

```
Gere o relatório diário de hoje.
Escreva o post da pauta de 15/12 sobre Dante.
Revise content/drafts/2026-12-10-revisar-nao-e-corrigir.md.
Analise esta vaga: <URL>.
Analise este post que encontrei: <texto>.
```

## Fluxo de publicação

```
drafts/ → revisão → sua aprovação → approved/ → você publica → published/
```

Nada vai para `approved/` sem sua autorização explícita. Nada é publicado pelo projeto. Ver `AGENTS.md`, seção 5.

## Automação

```powershell
# Gerar o relatório de hoje (não sobrescreve)
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\daily-report.ps1

# Regerar, ignorando o existente
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\daily-report.ps1 -Force

# Balanço semanal
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\weekly-report.ps1

# Ver o comando de agendamento sem criar a tarefa
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\setup-scheduler.ps1

# Criar a tarefa (10:00, dias úteis)
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\setup-scheduler.ps1 -Confirm
```

## Modelo

`opencode/big-pickle` — custo zero (input, output e cache). Configurado em `opencode.json`.

Se o modelo não estiver disponível na sua instalação, rode `/models` e escolha uma alternativa gratuita do provedor `opencode` (`*-free`), por exemplo: `flint-v1.1-free`, `muse-ember-1.1-free`, `seaglass-alpha-free`, `deepseek-v4.1-flash-free`. Não use modelo pago: o orçamento do projeto é R$ 0.

## Limitações conhecidas

- **Busca web paga desligada.** O provedor de `websearch` retorna HTTP 402. A pesquisa usa `webfetch` em fontes oficiais. Quando não houver acesso, o relatório registra a limitação em vez de inventar.
- **Lattes não é legível por requisição.** O conteúdo foi extraído do PDF por OCR local; o PDF é a referência.
- **ExecutionPolicy `Restricted`.** Os scripts exigem `-ExecutionPolicy Bypass` na chamada. A política da máquina não é alterada.
- **Relatório diário sem curadoria humana é rascunho.** A automação produz a base; a versão final é sua.

## Privacidade

Nenhuma credencial, senha ou cookie é armazenada. Nenhum dado privado de terceiros é coletado. Telefone e endereço residencial não são usados nos textos.

---

# Career Radar — Android + GitHub

Central pessoal no Android que consome os dados deste projeto a partir de um repositório privado no GitHub (`data/*.json`), com pesquisa diária automática às 08h17 (São Paulo) e solicitação manual pelo app — sem manter o computador ligado e sem serviços pagos.

> **Cópia canônica:** todo o desenvolvimento é feito em `C:\Users\kamik\Documents\career-radar`. Qualquer cópia em Downloads é backup congelado e não deve ser usada para desenvolvimento.

| Pasta | Função |
|---|---|
| `android/` | App Kotlin + Jetpack Compose (Material 3), Room offline, Keystore, Retrofit |
| `backend/` | Coletores Python (PublishNews público, RSS/Atom do IIC-SP, agenda HTML do IIC-SP e home pública da ABRALIC), deduplicação, classificação de compatibilidade e mesclagem que preserva dados curados |
| `data/` | `latest.json`, `metadata.json`, `news.json`, `events.json`, `history/AAAA-MM-DD.json`, `opportunities/opportunities.json`, `posts/posts.json` |
| `.github/workflows/` | `daily-research.yml` (testes + coleta + commit) e `android-build.yml` (testes + APK debug como artefato) |
| `docs/` | `INSTALLATION.md`, `GITHUB_SETUP.md`, `ARCHITECTURE.md` |

**Uso rápido:** crie o repositório privado, gere um Fine-grained PAT (Contents: Read-only; Actions: Read and write), dispare **Android Build** para obter `app-debug.apk`, instale no celular e configure owner/repo/branch/workflow/token na primeira tela. **Sincronizar** baixa o que já está no GitHub; **Pesquisar agora** dispara o workflow e aguarda confirmação. Nada é publicado automaticamente no LinkedIn.

Ver `docs/INSTALLATION.md` e `docs/GITHUB_SETUP.md`.
