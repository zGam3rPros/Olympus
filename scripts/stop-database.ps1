$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
docker compose --file (Join-Path $projectRoot 'docker-compose.yml') `
    --project-directory $projectRoot stop postgres
