<#
Dev helper: starts and stops the project's servers in the background,
so the terminal is never blocked.
Usage (from the repo root):  .\scripts\dev.ps1 <command>
#>
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [ValidateSet('up', 'infra-stop', 'start', 'stop', 'restart', 'ml-start', 'ml-stop', 'ui-start', 'ui-stop', 'logs', 'ml-logs', 'ui-logs', 'status')]
    [string]$Command
)

$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
$LogDir = Join-Path $Root '.dev-logs'
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
$ServerLog = Join-Path $LogDir 'server.log'
$ServerErr = Join-Path $LogDir 'server.err.log'
$MlLog = Join-Path $LogDir 'ml.log'
$MlErr = Join-Path $LogDir 'ml.err.log'
$UiLog = Join-Path $LogDir 'ui.log'
$UiErr = Join-Path $LogDir 'ui.err.log'

function Get-PortProcessId([int]$Port) {
    $conn = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($conn) { return $conn.OwningProcess }
    return $null
}

function Stop-Port([int]$Port, [string]$Name) {
    $procId = Get-PortProcessId $Port
    if ($procId) {
        & taskkill /PID $procId /T /F | Out-Null
        Write-Host "$Name stopped (process $procId)."
    } else {
        Write-Host "$Name is not running."
    }
}

function Wait-Ready([string]$Url, [int]$Seconds, [string]$Name) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $deadline) {
        try {
            Invoke-RestMethod -Uri $Url -TimeoutSec 2 | Out-Null
            Write-Host "$Name is UP." -ForegroundColor Green
            return
        } catch {
            Start-Sleep -Seconds 2
        }
    }
    Write-Host "$Name did not become ready within $Seconds seconds. Check the logs command." -ForegroundColor Yellow
}

function Invoke-Compose([string[]]$ComposeArgs) {
    Push-Location (Join-Path $Root 'infra')
    try { & docker compose @ComposeArgs } finally { Pop-Location }
}

function Start-Server {
    if (Get-PortProcessId 8080) { Write-Host 'core-service is already running on port 8080.'; return }
    $workDir = Join-Path $Root 'core-service'
    Start-Process -FilePath (Join-Path $workDir 'mvnw.cmd') -ArgumentList 'spring-boot:run' `
        -WorkingDirectory $workDir -WindowStyle Hidden `
        -RedirectStandardOutput $ServerLog -RedirectStandardError $ServerErr
    Write-Host 'Starting core-service in the background (about 30 seconds)...'
    Wait-Ready 'http://localhost:8080/actuator/health' 120 'core-service'
}

function Start-Ml {
    if (Get-PortProcessId 8000) { Write-Host 'ml-service is already running on port 8000.'; return }
    $workDir = Join-Path $Root 'ml-service'
    $fastapi = Join-Path $workDir '.venv\Scripts\fastapi.exe'
    if (-not (Test-Path $fastapi)) { throw "fastapi not found at $fastapi" }
    Start-Process -FilePath $fastapi -ArgumentList 'dev', 'app/main.py' `
        -WorkingDirectory $workDir -WindowStyle Hidden `
        -RedirectStandardOutput $MlLog -RedirectStandardError $MlErr
    Write-Host 'Starting ml-service in the background...'
    Wait-Ready 'http://127.0.0.1:8000/health' 60 'ml-service'
}

function Start-Ui {
    if (Get-PortProcessId 5173) { Write-Host 'UI is already running on port 5173.'; return }
    $workDir = Join-Path $Root 'frontend'
    if (-not (Test-Path (Join-Path $workDir 'node_modules'))) { throw 'Run npm install in the frontend folder first.' }
    Start-Process -FilePath 'npm.cmd' -ArgumentList 'run', 'dev' `
        -WorkingDirectory $workDir -WindowStyle Hidden `
        -RedirectStandardOutput $UiLog -RedirectStandardError $UiErr
    Write-Host 'Starting the dashboard UI in the background...'
    Wait-Ready 'http://localhost:5173' 60 'ui'
}

function Show-Log([string]$Path) {
    if (Test-Path $Path) { Get-Content -Path $Path -Tail 60 } else { Write-Host "No log yet: $Path" }
}

function Show-Status {
    $ports = [ordered]@{ 'core-service' = 8080; 'ml-service' = 8000; 'ui' = 5173; 'postgres' = 5433; 'redis' = 6380; 'kafka' = 9092 }
    foreach ($name in $ports.Keys) {
        $state = if (Get-PortProcessId $ports[$name]) { 'UP' } else { 'DOWN' }
        '{0,-13} port {1,-5} {2}' -f $name, $ports[$name], $state
    }
}

switch ($Command) {
    'up'         { Invoke-Compose @('up', '-d'); Invoke-Compose @('ps') }
    'infra-stop' { Invoke-Compose @('stop') }
    'start'      { Start-Server }
    'stop'       { Stop-Port 8080 'core-service' }
    'restart'    { Stop-Port 8080 'core-service'; Start-Sleep -Seconds 2; Start-Server }
    'ml-start'   { Start-Ml }
    'ml-stop'    { Stop-Port 8000 'ml-service' }
    'ui-start'   { Start-Ui }
    'ui-stop'    { Stop-Port 5173 'ui' }
    'logs'       { Show-Log $ServerLog; Show-Log $ServerErr }
    'ml-logs'    { Show-Log $MlLog; Show-Log $MlErr }
    'ui-logs'    { Show-Log $UiLog; Show-Log $UiErr }
    'status'     { Show-Status }
}