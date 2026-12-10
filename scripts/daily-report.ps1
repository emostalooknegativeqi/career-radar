<#
.SYNOPSIS
    Gera o relatório diário do LinkedIn Manager.

.DESCRIPTION
    Monta um prompt com a data, o calendário e as lacunas conhecidas, chama o
    OpenCode com o modelo gratuito opencode/big-pickle e grava o resultado em
    reports/daily/AAAA-MM-DD.md.

    Nunca sobrescreve um relatório existente, a menos que -Force seja usado.
    Se o OpenCode falhar, grava um esqueleto a partir do template e registra o
    erro no log, para que o dia não fique sem arquivo.

.PARAMETER Date
    Data do relatório, no formato AAAA-MM-DD. Padrão: hoje.

.PARAMETER Force
    Regera o arquivo mesmo que já exista.

.PARAMETER Offline
    Não chama o OpenCode. Apenas grava o esqueleto do relatório.

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\daily-report.ps1

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\daily-report.ps1 -Date 2026-12-10 -Force
#>
[CmdletBinding()]
param(
    [string]$Date = (Get-Date -Format 'yyyy-MM-dd'),
    [switch]$Force,
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'

# O console do PowerShell 5.1 usa a página de código local por padrão. Sem isto,
# acentos saem corrompidos e a saída UTF-8 do OpenCode é decodificada errado.
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }

# --- Caminhos -------------------------------------------------------------
$ScriptDir  = $PSScriptRoot
$Root       = Split-Path -Parent $ScriptDir
$ReportDir  = Join-Path $Root 'reports\daily'
$LogDir     = Join-Path $Root 'reports\.logs'
$OutFile    = Join-Path $ReportDir "$Date.md"
$LogFile    = Join-Path $LogDir ("daily-" + (Get-Date -Format 'yyyy-MM-dd') + ".log")

foreach ($dir in @($ReportDir, $LogDir)) {
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
}

function Write-Log {
    param([string]$Message, [string]$Level = 'INFO')
    $line = "{0} [{1}] {2}" -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'), $Level, $Message
    Add-Content -Path $LogFile -Value $line -Encoding UTF8
    Write-Host $line
}

function Save-Utf8NoBom {
    param([string]$Path, [string]$Content)
    $enc = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($Path, $Content, $enc)
}

# --- Validação de data ----------------------------------------------------
try {
    $parsed = [datetime]::ParseExact($Date, 'yyyy-MM-dd', [Globalization.CultureInfo]::InvariantCulture)
} catch {
    Write-Log "Data inválida: '$Date'. Use AAAA-MM-DD." 'ERROR'
    exit 2
}

# --- Evitar duplicação ----------------------------------------------------
if ((Test-Path $OutFile) -and -not $Force) {
    Write-Log "Relatório já existe: $OutFile. Nada a fazer (use -Force para regerar)."
    exit 0
}

function New-Skeleton {
    param([string]$Reason)
    # O esqueleto não usa o template com placeholders: um relatório com campos
    # vazios entre chaves parece preenchido. Aqui cada seção diz o que não foi
    # verificado, o que é informação honesta.
    $vazio = 'Nada verificado nesta data.'
    $text = @"
# Relatório diário — $($parsed.ToString('dd/MM/yyyy'))

> Gerado automaticamente por ``scripts/daily-report.ps1``. Este é um esqueleto, não um relatório curado.
> Motivo: $Reason

## 1. Três notícias relevantes

$vazio

## 2. Duas oportunidades profissionais

$vazio

## 3. Dois eventos ou oportunidades acadêmicas

$vazio

## 4. Três instituições para acompanhar

$vazio

## 5. Três profissionais relevantes

$vazio

## 6. Uma publicação completa sugerida

$vazio

## 7. Dois comentários sugeridos

$vazio

## 8. Uma recomendação de networking

$vazio

## 9. Análise de posicionamento

$vazio

---

## Checagem de qualidade

- [ ] Toda notícia tem URL e data
- [ ] Nenhuma vaga sem link
- [ ] Nenhum nome inventado
- [ ] Nenhuma afirmação sobre o titular sem base em ``knowledge/``
- [ ] Seções vazias marcadas como vazias
"@
    Save-Utf8NoBom -Path $OutFile -Content $text
}

if ($Offline) {
    New-Skeleton -Reason 'Geração offline solicitada (-Offline).'
    Write-Log "Esqueleto gravado (offline): $OutFile"
    exit 0
}

# --- Localizar o OpenCode -------------------------------------------------
# A tarefa agendada pode iniciar em C:\Windows\System32. Sem isto, o OpenCode
# não encontra opencode.json, AGENTS.md nem as pastas do projeto.
Set-Location -Path $Root

$opencode = $null
foreach ($candidate in @('opencode.cmd', 'opencode.exe')) {
    $cmd = Get-Command $candidate -ErrorAction SilentlyContinue
    if ($cmd) { $opencode = $cmd.Source; break }
}
if (-not $opencode) {
    New-Skeleton -Reason 'OpenCode não encontrado no PATH. Relatório não gerado automaticamente.'
    Write-Log 'OpenCode não encontrado no PATH. Esqueleto gravado.' 'WARN'
    exit 3
}

# --- Montar o prompt -----------------------------------------------------
$calendar = Join-Path $Root 'content\editorial-calendar.md'
$calendarHint = if (Test-Path $calendar) { Get-Content $calendar -Raw -Encoding UTF8 } else { '(calendário indisponível)' }

$prompt = @"
Você é o agente principal do projeto LinkedIn Manager, em $Root.

Tarefa: gerar o relatório diário de $($parsed.ToString('dd/MM/yyyy')) seguindo exatamente
a estrutura de templates/daily-report.md (9 seções).

Regras obrigatórias:
- Leia AGENTS.md, knowledge/*.md e research/*.md antes de escrever.
- Não invente notícia, vaga, evento, instituição, pessoa ou URL. Sem verificação, escreva
  "Nada verificado nesta data" na seção.
- Se for pesquisar, use apenas webfetch em fontes oficiais (websearch está desligado, HTTP 402).
- Toda notícia precisa de título, resumo, data, URL e fonte.
- Toda vaga precisa de URL e data de publicação.
- A publicação sugerida deve existir em content/drafts/ ou ser indicada como pendente.
- Português brasileiro. Sem emoji, sem linguagem de coaching.

Responda SOMENTE com o markdown final do relatório, começando por:
# Relatório diário — $($parsed.ToString('dd/MM/yyyy'))

Calendário vigente (referência, não copie):
$calendarHint
"@

$promptFile = Join-Path $env:TEMP ("linkedin-manager-prompt-" + $Date + ".md")
Save-Utf8NoBom -Path $promptFile -Content $prompt

Write-Log "Gerando relatório de $Date com opencode/big-pickle..."

# --- Executar -------------------------------------------------------------
# --format json evita o banner e os códigos ANSI no relatório. A saída é
# JSONL: um evento por linha. Aproveitamos apenas o texto da última mensagem,
# que é a resposta final, e descartamos narração intermediária.
$stdoutFile = Join-Path $env:TEMP ("linkedin-manager-out-" + $Date + ".jsonl")
$stderrFile = Join-Path $env:TEMP ("linkedin-manager-err-" + $Date + ".log")
$output = ''
$exitCode = 1

try {
    & $opencode run --format json --model opencode/big-pickle --title "Relatório diário $Date" --file $promptFile "Gere o relatório diário conforme o arquivo anexado. Responda apenas com o markdown final." 1> $stdoutFile 2> $stderrFile
    $exitCode = $LASTEXITCODE
} catch {
    $output = $_.Exception.Message
    $exitCode = 1
}

if ($exitCode -eq 0 -and (Test-Path $stdoutFile)) {
    $events = New-Object System.Collections.ArrayList
    foreach ($line in Get-Content -Path $stdoutFile -Encoding UTF8) {
        if ([string]::IsNullOrWhiteSpace($line)) { continue }
        try { [void]$events.Add(($line | ConvertFrom-Json)) } catch { }
    }
    $textEvents = @($events | Where-Object { $_.type -eq 'text' -and $_.part -and $_.part.text })
    if ($textEvents.Count -gt 0) {
        $lastMessage = $textEvents[$textEvents.Count - 1].part.messageID
        $output = (@($textEvents | Where-Object { $_.part.messageID -eq $lastMessage } | ForEach-Object { $_.part.text }) -join "`n")
    }
}

$output = [regex]::Replace($output, '\x1b\[[0-9;]*[A-Za-z]', '')

if ($output -match '(?m)^#\s+Relat[óo]rio di[áa]rio') {
    $idx = [regex]::Match($output, '(?m)^#\s+Relat[óo]rio di[áa]rio').Index
    $output = $output.Substring($idx)
}

if ($exitCode -ne 0 -or [string]::IsNullOrWhiteSpace($output)) {
    if (Test-Path $stderrFile) {
        $errTail = (Get-Content -Path $stderrFile -Tail 20 -ErrorAction SilentlyContinue) -join ' | '
        if ($errTail) { Write-Log ("stderr: " + $errTail) 'WARN' }
    }
    New-Skeleton -Reason "Falha na geração automática (código $exitCode). Verifique reports/.logs/."
    Write-Log "Falha na geração (código $exitCode). Esqueleto gravado." 'ERROR'
    exit $exitCode
}

Save-Utf8NoBom -Path $OutFile -Content $output.Trim()
Write-Log "Relatório gravado: $OutFile"
exit 0
