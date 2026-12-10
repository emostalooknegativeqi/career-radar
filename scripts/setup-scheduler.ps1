<#
.SYNOPSIS
    Mostra (ou cria) a tarefa do Windows que gera o relatório diário às 10:00.

.DESCRIPTION
    Sem -Confirm, o script apenas mostra o que faria. Nada é alterado no sistema.

    Com -Confirm, registra a tarefa LinkedInManager-DailyReport para o usuário
    atual, de segunda a sexta, às 10:00. A tarefa chama o PowerShell com
    -ExecutionPolicy Bypass apenas para este script; a política da máquina não
    é alterada.

    Observação: -Confirm aqui é um parâmetro comum deste script (não o
    -Confirm automático do PowerShell), porque o script não usa CmdletBinding.

.PARAMETER Confirm
    Cria a tarefa de verdade. Sem este parâmetro, apenas simula.

.PARAMETER Remove
    Remove a tarefa, se existir. Não combine com -Confirm.

.PARAMETER Time
    Horário diário, no formato HH:mm. Padrão: 10:00.

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\setup-scheduler.ps1

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\setup-scheduler.ps1 -Confirm

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\setup-scheduler.ps1 -Remove
#>
param(
    [switch]$Confirm,
    [switch]$Remove,
    [string]$Time = '10:00'
)

$ErrorActionPreference = 'Stop'

# O console do PowerShell 5.1 usa a página de código local por padrão.
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }

$TaskName = 'LinkedInManager-DailyReport'
$Root     = Split-Path -Parent $PSScriptRoot
$Script   = Join-Path $PSScriptRoot 'daily-report.ps1'

if (-not (Test-Path $Script)) {
    Write-Host "Script não encontrado: $Script" -ForegroundColor Red
    exit 2
}

if ($Time -notmatch '^([01]\d|2[0-3]):[0-5]\d$') {
    Write-Host "Horário inválido: '$Time'. Use HH:mm (por exemplo, 10:00)." -ForegroundColor Red
    exit 2
}

if ($Confirm -and $Remove) {
    Write-Host 'Use -Confirm ou -Remove, não os dois.' -ForegroundColor Red
    exit 2
}

$argument = '-WindowStyle Hidden -NoProfile -ExecutionPolicy Bypass -File "' + $Script + '"'
$existing = Get-ScheduledTask -TaskName $TaskName -ErrorAction SilentlyContinue

if ($Remove) {
    if (-not $existing) {
        Write-Host "A tarefa '$TaskName' não existe. Nada a remover."
        exit 0
    }
    Unregister-ScheduledTask -TaskName $TaskName -Confirm:$false
    Write-Host "Tarefa removida: $TaskName"
    exit 0
}

if (-not $Confirm) {
    Write-Host ''
    Write-Host 'SIMULAÇÃO — nada será alterado no sistema.' -ForegroundColor Yellow
    Write-Host ''
    Write-Host "Tarefa:      $TaskName"
    Write-Host "Horário:     $Time, de segunda a sexta"
    Write-Host "Ação:        powershell.exe $argument"
    Write-Host "Script:      $Script"
    Write-Host "Pasta:       $Root"
    if ($existing) {
        Write-Host ''
        Write-Host "Atenção: a tarefa '$TaskName' já existe e seria substituída." -ForegroundColor Yellow
    }
    Write-Host ''
    Write-Host 'Para criar a tarefa, rode de novo com -Confirm:'
    Write-Host "  powershell -NoProfile -ExecutionPolicy Bypass -File `"$PSCommandPath`" -Confirm"
    Write-Host ''
    Write-Host 'Requisitos: OpenCode instalado e opencode.cmd no PATH do usuário.'
    Write-Host 'A tarefa roda com o usuário atual; nenhuma senha é armazenada por este script.'
    exit 0
}

# --- Criação efetiva ------------------------------------------------------
try {
    $action = New-ScheduledTaskAction -Execute 'powershell.exe' -Argument $argument -WorkingDirectory $Root
    $trigger = New-ScheduledTaskTrigger -Weekly -DaysOfWeek Monday, Tuesday, Wednesday, Thursday, Friday -At $Time
    $settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -ExecutionTimeLimit (New-TimeSpan -Minutes 30)
    $description = 'Gera o relatório diário do LinkedIn Manager (OpenCode, opencode/big-pickle).'

    Register-ScheduledTask -TaskName $TaskName -Action $action -Trigger $trigger -Settings $settings -Description $description -Force | Out-Null
} catch {
    Write-Host "Falha ao criar a tarefa: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host 'Alternativa manual (executar como administrador, ajustando os caminhos):'
    Write-Host "  schtasks /Create /TN `"$TaskName`" /SC WEEKLY /D MON,TUE,WED,THU,FRI /ST $Time /TR `"powershell.exe $argument`""
    exit 3
}

Write-Host "Tarefa criada: $TaskName" -ForegroundColor Green
Write-Host "Horário: $Time, segunda a sexta"
Write-Host "Para conferir:  Get-ScheduledTask -TaskName $TaskName | Get-ScheduledTaskInfo"
Write-Host "Para remover:   powershell -NoProfile -ExecutionPolicy Bypass -File `"$PSCommandPath`" -Remove"
exit 0
