$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$serverRoot = Join-Path $projectRoot 'server'
$java = Join-Path $projectRoot 'tools\jdk-25\bin\java.exe'
$paper = Join-Path $serverRoot 'paper.jar'

if (-not (Test-Path -LiteralPath $java)) { throw 'Run the Olympus tool bootstrap first; Java 25 is missing.' }
if (-not (Test-Path -LiteralPath $paper)) { throw 'paper.jar is missing.' }

$eula = Get-Content -Raw (Join-Path $serverRoot 'eula.txt')
if ($eula -notmatch '(?m)^eula=true\s*$') {
    throw 'Read the Minecraft EULA and personally change server/eula.txt to eula=true before starting.'
}

Push-Location $serverRoot
try {
    & $java -Xms2G -Xmx4G -XX:+UseG1GC -jar $paper --nogui
} finally {
    Pop-Location
}
