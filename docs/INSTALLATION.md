# Instalação — Career Radar

## 1. Pré-requisitos

- **Android Studio** (Ladybug ou superior) instalado no computador, **ou** apenas o navegador para baixar o APK do GitHub Actions.
- Conta no **GitHub** (gratuita).
- Celular Android 8.0+ (API 26+) com permissão para instalar apps de fontes desconhecidas durante a instalação do APK debug.

Nenhum serviço pago é necessário. Sem Firebase, sem Supabase, sem servidor contínuo.

## 2. Obter o APK

### Opção A — Baixar do GitHub Actions (recomendado)

1. No repositório privado, abra **Actions → Android Build — Career Radar**.
2. Abra o run mais recente concluído com sucesso.
3. Em **Artifacts**, baixe `career-radar-debug`.
4. Descompacte e copie `app-debug.apk` para o celular.

### Opção B — Compilar localmente

```powershell
cd android
.\gradlew.bat :app:assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.

## 3. Instalar no celular

1. Transfira `app-debug.apk` para o aparelho.
2. Abra o arquivo e permita **Instalar apps desconhecidos** quando solicitado (configuração por app/fonte).
3. Toque em **Instalar**. Abra **Career Radar**.

> Android pode mostrar aviso sobre app sem Play Protect — é esperado para APK debug fora da loja. Revise o desenvolvedor (você mesmo) antes de instalar.

## 4. Primeira configuração01

Na tela inicial, preencha:

| Campo | Valor |
|---|---|
| Proprietário | seu usuário/organização do GitHub |
| Nome do repositório | ex.: `career-radar` |
| Branch | `main` |
| Workflow | `daily-research.yml` |
| Token | Fine-grained PAT (ver `GITHUB_SETUP.md`) |

Toque em **Salvar configuração**. O token vai para o Android Keystore deste aparelho.

## 5. Uso diário

- **Sincronizar** — baixa os dados mais recentes já gravados no GitHub (`data/*.json`) para o banco local (Room). Funciona offline depois disso.
- **Pesquisar agora** — solicita uma nova execução do workflow diário ao GitHub Actions e acompanha o estado (aguardando → em execução → concluída/com erro). Não confunda com sincronizar.

## 6. Atualizações

Repita o passo 2 (novo artefato) e instale por cima. Favoritos e candidaturas ficam no Room e não são apagados por uma atualização normal.

## 7. Problemas comuns

- **Tela de configuração reaparece** → token apagado; reconfigure em *Mais → Configurações*.
- **Erro 401/403 ao sincronizar** → token expirado ou permissões erradas (Contents: Read-only; Actions: Read and write).
- **Nada aparece após sincronizar** → verifique se os arquivos existem em `data/` no repositório (branch correta).
- **Pesquisa não conclui** → abra o run em Actions no navegador; o app não afirma conclusão antes da confirmação do GitHub.
