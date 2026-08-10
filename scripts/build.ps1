$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$env:JAVA_HOME = Join-Path $projectRoot 'tools\jdk-25'
$gradle = Join-Path $projectRoot 'tools\gradle-9.6.1\bin\gradle.bat'

& $gradle --project-dir $projectRoot clean test shadowJar
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$plugin = Get-ChildItem -LiteralPath (Join-Path $projectRoot 'prisoncore\build\libs') `
    -Filter 'PrisonCore-*.jar' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $plugin) { throw 'PrisonCore JAR was not produced.' }

Copy-Item -LiteralPath $plugin.FullName `
    -Destination (Join-Path $projectRoot 'server\plugins\PrisonCore.jar') -Force
Write-Host "Installed $($plugin.Name) into the local Paper server."
