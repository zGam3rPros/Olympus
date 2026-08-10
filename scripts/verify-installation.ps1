$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$required = @(
    'tools\jdk-25\bin\java.exe',
    'tools\gradle-9.6.1\bin\gradle.bat',
    'server\paper.jar',
    'server\plugins\LuckPerms-Bukkit.jar',
    'prisoncore\src\main\resources\db\migration\V1__initial_schema.sql',
    'docs\Olympus_Prison_V1.0_Master_Specification.docx',
    'docs\Olympus_PrisonCore_Architecture_V1_Frozen.docx'
)

$missing = $required | Where-Object { -not (Test-Path -LiteralPath (Join-Path $projectRoot $_)) }
if ($missing) {
    $missing | ForEach-Object { Write-Error "Missing: $_" }
    exit 1
}

& (Join-Path $projectRoot 'tools\jdk-25\bin\java.exe') -version
Write-Host 'Olympus local installation files are present.'
