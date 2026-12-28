param([switch]$Test)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$jdk = Get-Command javac -ErrorAction SilentlyContinue
if (!$jdk) {
    $candidate = Get-ChildItem 'C:\Program Files\Eclipse Adoptium\jdk-17*\bin\javac.exe' -ErrorAction SilentlyContinue | Select-Object -First 1
    if (!$candidate) { throw 'Install JDK 17 or later and add its bin folder to PATH.' }
    $compiler = $candidate.FullName
} else { $compiler = $jdk.Source }
New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = @(Get-ChildItem -LiteralPath src -Recurse -Filter *.java | ForEach-Object FullName)
if ($Test) { $sources += @(Get-ChildItem -LiteralPath test -Filter *.java | ForEach-Object FullName) }
& $compiler --release 17 -encoding UTF-8 -d out @sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
if ($Test) {
    $java = Join-Path (Split-Path $compiler) 'java.exe'
    & $java -cp out OperationsTest
    if ($LASTEXITCODE -ne 0) { throw 'Tests failed.' }
}
