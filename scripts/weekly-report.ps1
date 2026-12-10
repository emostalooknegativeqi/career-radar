<#
.SYNOPSIS
    Gera o balanço semanal do LinkedIn Manager a partir do que existe no disco.

.DESCRIPTION
    Não chama modelo e não inventa conteúdo. Conta arquivos, lista o que mudou
    na semana e deixa a seção de leitura analítica marcada como pendente de
    curadoria.

    O arquivo de saída é reports/weekly/AAAA-Www.md. Nunca sobrescreve um
    relatório existente, a menos que -Force seja usado.

.PARAMETER Date
    Qualquer data dentro da semana desejada, no formato AAAA-MM-DD.
    Padrão: hoje.

.PARAMETER Force
    Regera o arquivo mesmo que já exista.

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\weekly-report.ps1

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\weekly-report.ps1 -Date 2026-12-07
#>
param(
    [string]$Date = (Get-Date -Format 'yyyy-MM-dd'),
    [switch]$Force
)

$ErrorActionPreference = 'Stop'

# O console do PowerShell 5.1 usa a página de código local por padrão.
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }

# --- Caminhos -------------------------------------------------------------
$ScriptDir = $PSScriptRoot
$Root      = Split-Path -Parent $ScriptDir
$DraftDir  = Join-Path $Root 'content\drafts'
$ApprDir   = Join-Path $Root 'content\approved'
$PubDir    = Join-Path $Root 'content\published'
$WeekDir   = Join-Path $Root 'reports\weekly'
$Knowledge = Join-Path $Root 'knowledge\missing-information.md'

foreach ($dir in @($WeekDir)) {
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
}

function Save-Utf8NoBom {
    param([string]$Path, [string]$Content)
    $enc = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($Path, $Content, $enc)
}

function Get-IsoWeek {
    param([datetime]$Day)
    $d = $Day.Date
    $dow = (([int]$d.DayOfWeek + 6) % 7) + 1   # segunda = 1 ... domingo = 7
    $thursday = $d.AddDays(4 - $dow)
    $year = $thursday.Year
    $jan1 = New-Object datetime($year, 1, 1)
    $week = [int][math]::Floor((($thursday - $jan1).Days) / 7) + 1
    return [pscustomobject]@{ Year = $year; Week = $week; Monday = $d.AddDays(1 - $dow) }
}

function Get-MarkdownFiles {
    param([string]$Path)
    if (-not (Test-Path $Path)) { return @() }
    return @(Get-ChildItem -Path $Path -Filter '*.md' -File -ErrorAction SilentlyContinue)
}

function Count-Estado {
    param([string]$Path, [string]$Estado)
    $files = Get-MarkdownFiles -Path $Path
    if ($files.Count -eq 0) { return 0 }
    $matches = Select-String -Path ($files | ForEach-Object { $_.FullName }) -Pattern ("^estado:\s*" + [regex]::Escape($Estado) + "\s*$") -AllMatches -ErrorAction SilentlyContinue
    if (-not $matches) { return 0 }
    return @($matches | Select-Object -ExpandProperty Path -Unique).Count
}

# --- Validação de data ----------------------------------------------------
try {
    $reference = [datetime]::ParseExact($Date, 'yyyy-MM-dd', [Globalization.CultureInfo]::InvariantCulture)
} catch {
    Write-Host "Data inválida: '$Date'. Use AAAA-MM-DD." -ForegroundColor Red
    exit 2
}

$iso = Get-IsoWeek -Day $reference
$weekStart = $iso.Monday.Date
$weekEnd = $weekStart.AddDays(6)
$label = "{0}-W{1:00}" -f $iso.Year, $iso.Week
$outFile = Join-Path $WeekDir "$label.md"

if ((Test-Path $outFile) -and -not $Force) {
    Write-Host "Relatório já existe: $outFile. Nada a fazer (use -Force para regerar)."
    exit 0
}

# --- Contagens ------------------------------------------------------------
$drafts = Get-MarkdownFiles -Path $DraftDir
$approved = Get-MarkdownFiles -Path $ApprDir
$published = Get-MarkdownFiles -Path $PubDir

$draftsTotal = $drafts.Count
$approvedTotal = $approved.Count
$publishedTotal = $published.Count

$draftsRascunho = Count-Estado -Path $DraftDir -Estado 'rascunho'
$draftsRevisado = Count-Estado -Path $DraftDir -Estado 'revisado'
$draftsAprovado = Count-Estado -Path $DraftDir -Estado 'aprovado'

$newThisWeek = @($drafts | Where-Object { $_.LastWriteTime.Date -ge $weekStart -and $_.LastWriteTime.Date -le $weekEnd } | Sort-Object Name)

$abertas = 0
if (Test-Path $Knowledge) {
    $abertas = @(Select-String -Path $Knowledge -Pattern '\|\s*aberta\b' -AllMatches -ErrorAction SilentlyContinue).Count
}

# --- Texto do relatório ---------------------------------------------------
$newList = if ($newThisWeek.Count -eq 0) {
    '- Nenhum rascunho criado ou alterado no período.'
} else {
    ($newThisWeek | ForEach-Object { "- ``" + $_.Name + "`` (" + $_.LastWriteTime.ToString('dd/MM/yyyy HH:mm') + ")" }) -join "`r`n"
}

$text = @"
# Balanço semanal — $label

- **Período:** $($weekStart.ToString('dd/MM/yyyy')) a $($weekEnd.ToString('dd/MM/yyyy'))
- **Gerado em:** $(Get-Date -Format 'dd/MM/yyyy HH:mm')
- **Fonte:** contagem de arquivos em disco. Nenhum dado inferido.

## Produção

| Indicador | Valor |
|---|---|
| Rascunhos em ``content/drafts/`` | $draftsTotal |
| Rascunhos com estado ``rascunho`` | $draftsRascunho |
| Rascunhos com estado ``revisado`` | $draftsRevisado |
| Rascunhos com estado ``aprovado`` (aguardando publicação) | $draftsAprovado |
| Textos em ``content/approved/`` | $approvedTotal |
| Textos em ``content/published/`` | $publishedTotal |
| Lacunas abertas em ``knowledge/missing-information.md`` | $abertas |

## O que mudou nesta semana

$newList

## Leitura da semana

Pendente de curadoria. Este script apenas conta arquivos; a análise do que
funcionou, do que foi abandonado e do que precisa ser lido antes da próxima
pauta é feita pelo agente principal ou pelo titular.

## Próxima semana

- [ ] Conferir o calendário em ``content/editorial-calendar.md``
- [ ] Revisar os rascunhos parados há mais de 7 dias
- [ ] Verificar se algum texto aprovado ainda não foi publicado manualmente
- [ ] Revisar as lacunas abertas e responder pelo menos uma

## Checagem de qualidade

- [ ] Os números acima são contagens reais, não estimativas
- [ ] Nenhuma seção foi preenchida por plausibilidade
"@

Save-Utf8NoBom -Path $outFile -Content $text
Write-Host "Relatório gravado: $outFile"
exit 0
