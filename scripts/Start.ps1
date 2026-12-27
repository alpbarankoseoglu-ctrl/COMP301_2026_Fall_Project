$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
docker info --format '{{.ServerVersion}}'
if ($LASTEXITCODE -ne 0) { throw 'Start Docker Desktop in Linux container mode, then retry.' }
if (!(Test-Path .env)) {
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $lines = foreach ($line in (Get-Content .env.example)) {
        $bytes = New-Object byte[] 32
        $rng.GetBytes($bytes)
        $line + [BitConverter]::ToString($bytes).Replace('-', '')
    }
    $rng.Dispose()
    Set-Content .env -Value $lines -Encoding ASCII
}
docker compose up -d --build
if ($LASTEXITCODE -ne 0) { throw 'Compose failed. Check the Docker output above.' }
Write-Host 'Waiting for all four services...'
$deadline = (Get-Date).AddMinutes(5)
do {
    $ready = $true
    foreach ($port in 8081..8084) {
        try {
            $status = Invoke-RestMethod "http://127.0.0.1:$port/actuator/health" -TimeoutSec 3
            if ($status.status -ne 'UP') { $ready = $false }
        } catch { $ready = $false }
    }
    if ($ready) {
        Write-Host 'Open http://localhost:8080 and create a demo account.'
        Start-Process 'http://localhost:8080'
        exit 0
    }
    Start-Sleep -Seconds 3
} while ((Get-Date) -lt $deadline)
docker compose ps
throw 'Still waiting. Inspect docker compose logs --tail 50'
