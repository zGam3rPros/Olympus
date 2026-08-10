param(
    [string]$Reason = 'manual'
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$backupRoot = Join-Path $projectRoot 'backups'
$safeReason = $Reason -replace '[^a-zA-Z0-9_-]', '_'
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$fileName = "olympus-$timestamp-$safeReason.sql.gz"
$containerPath = "/backups/$fileName"

docker exec olympus-postgres sh -c `
    "pg_dump --clean --if-exists --no-owner -U olympus olympus | gzip > '$containerPath'"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "Created backup: $(Join-Path $backupRoot $fileName)"
