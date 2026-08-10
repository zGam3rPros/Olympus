$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw 'Docker Desktop is not installed or not available in PATH.'
}

docker compose --file (Join-Path $projectRoot 'docker-compose.yml') `
    --project-directory $projectRoot up -d postgres
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

docker compose --file (Join-Path $projectRoot 'docker-compose.yml') `
    --project-directory $projectRoot ps
