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

Pré-requisitos locais: **JDK 17** e **Android SDK** (plataforma 35 + build-tools 35),
ou o Android Studio, que fornece os dois. Na primeira compilação local, crie
`android/local.properties` (não versionado) apontando para o SDK:

```properties
sdk.dir=C:\\Users\\SEU_USUARIO\\AppData\\Local\\Android\\Sdk
```

O Gradle Wrapper está **versionado** (`android/gradlew.bat` +
`android/gradle/wrapper/gradle-wrapper.jar`, Gradle 8.14.3 — compatível com
AGP 8.13 e JDK 17), então não é preciso instalar o Gradle à parte:

```powershell
cd C:\Users\kamik\Documents\career-radar\android
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.

## 3. Instalar no celular

1. Transfira `app-debug.apk` para o aparelho.
2. Abra o arquivo e permita **Instalar apps desconhecidos** quando solicitado (configuração por app/fonte).
3. Toque em **Instalar**. Abra **Career Radar**.

> Android pode mostrar aviso sobre app sem Play Protect — é esperado para APK debug fora da loja. Revise o desenvolvedor (você mesmo) antes de instalar.

## 4. Primeira configuração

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

> **Sobre o APK via GitHub Actions:** o artefato só é produzido quando o código está no repositório remoto. O agente de desenvolvimento **não faz push** — quem empurra a branch `main` ao GitHub é o titular, manualmente. Depois do push (ou de um dispatch manual pelo navegador), **Actions → Android Build** roda os testes unitários e gera `career-radar-debug`. Sem o push, a opção B acima é o caminho para o APK local.

## 7. Problemas comuns

- **Tela de configuração reaparece** → token apagado; reconfigure em *Mais → Configurações*.
- **Erro 401/403 ao sincronizar** → token expirado ou permissões erradas (Contents: Read-only; Actions: Read and write).
- **Nada aparece após sincronizar** → verifique se os arquivos existem em `data/` no repositório (branch correta).
- **Pesquisa não conclui** → abra o run em Actions no navegador; o app não afirma conclusão antes da confirmação do GitHub.
