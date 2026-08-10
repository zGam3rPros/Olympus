$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot

Write-Host 'Installing Docker Desktop...'
winget.exe install --exact --id Docker.DockerDesktop `
    --accept-source-agreements --accept-package-agreements --silent --disable-interactivity
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$dockerDesktop = 'C:\Program Files\Docker\Docker\Docker Desktop.exe'
$dockerCli = 'C:\Program Files\Docker\Docker\resources\bin\docker.exe'
if (-not (Test-Path -LiteralPath $dockerDesktop)) {
    throw 'Docker Desktop executable was not installed in the expected location.'
}

Start-Process -FilePath $dockerDesktop -WindowStyle Hidden

$ready = $false
for ($attempt = 1; $attempt -le 60; $attempt++) {
    Start-Sleep -Seconds 3
    & $dockerCli info *> $null
    if ($LASTEXITCODE -eq 0) {
        $ready = $true
        break
    }
}
if (-not $ready) {
    throw 'Docker Desktop did not become ready within three minutes.'
}

powershell.exe -NoProfile -ExecutionPolicy Bypass `
    -File (Join-Path $PSScriptRoot 'start-database.ps1')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host 'Docker and Olympus PostgreSQL are ready.'
Write-Host 'Run scripts\start-server.cmd to launch Minecraft.'
