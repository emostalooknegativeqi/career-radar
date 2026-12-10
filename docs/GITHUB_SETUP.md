# Configuração do GitHub — Career Radar

O GitHub é o repositório central dos resultados. O repositório deve ser **privado**.

## 1. Criar o repositório

1. GitHub → **New repository** → nome (ex.: `career-radar`) → **Private** → Create.
2. Envie este projeto (incluindo `data/`, `backend/`, `.github/workflows/`, `android/`).
3. Confirme que `data/latest.json`, `data/metadata.json`, `data/history/`, `data/opportunities/` e `data/posts/` existem.

## 2. Criar o Fine-grained PAT do aplicativo

> O token do celular é **somente leitura** de conteúdo + escrita de Actions (disparar workflow). Ele **não** escreve arquivos.

1. Avatar → **Settings → Developer settings → Fine-grained tokens → Generate new token**.
2. **Token name**: `career-radar-android`.
3. **Expiration**: escolha um prazo (ex.: 90 dias) e renove antes de vencer.
4. **Resource owner**: você.
5. **Repository access**: **Only select repositories** → selecione apenas este repositório.
6. **Permissions → Repository permissions**:
   - **Contents: Read-only**
   - **Actions: Read and write**
7. Gere o token **uma vez** e cole no app (tela de configuração). Não cole em JSON, logs ou issues.

O app guarda o token com **Android Keystore** neste aparelho, nunca o registra em logs e permite substituir/apagar em *Mais → Configurações*.

## 3. Permissão de escrita (apenas o workflow)

Apenas o workflow `daily-research.yml` escreve arquivos, usando o `GITHUB_TOKEN` automático com:

```yaml
permissions:
  contents: write
```

Não crie nenhum outro token com escrita de conteúdo. O aplicativo não deve ter permissão para modificar arquivos do repositório.

## 4. Habilitar os workflows

1. **Actions** → confirme que `Daily Research — Career Radar` e `Android Build — Career Radar` aparecem.
2. Se aparecerem desabilitados, clique em **Enable workflow**.
3. Teste manual: **Daily Research → Run workflow** (branch `main`) e acompanhe o log.

Agendamento: diário às **08h17 America/Sao_Paulo** (`17 11 * * *` UTC). O commit automático só ocorre quando `data/` muda (`[skip ci]`).

## 5. Secrets

Nenhum secret obrigatório para o fluxo básico (debug). Para **release assinada** no futuro (opcional):

| Secret | Uso |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | keystore codificado em base64 |
| `ANDROID_KEY_ALIAS` | alias da chave |
| `ANDROID_KEYSTORE_PASSWORD` | senha do keystore |
| `ANDROID_KEY_PASSWORD` | senha da chave |

Nunca versione chaves privadas. Sem esses secrets, o workflow gera apenas `app-debug.apk` instalável.

## 6. Solicitar pesquisa pelo celular

O app chama `POST /repos/{owner}/{repo}/actions/workflows/daily-research.yml/dispatches` com `ref` da branch configurada e depois consulta `GET .../actions/runs` até concluir. Evite toques repetidos enquanto houver execução em andamento (o botão é desabilitado nesses estados).

## 7. Consultar histórico

- No app: **Mais → Histórico** (agrupado por data de descoberta/criação).
- No repositório: `data/history/AAAA-MM-DD.json` (um por dia) + `data/latest.json` (foto atual).
