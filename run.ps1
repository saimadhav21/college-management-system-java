$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
& (Join-Path $PSScriptRoot 'build.ps1')
$java = Get-Command java -ErrorAction SilentlyContinue
if ($java) { & $java.Source -cp out Main }
else {
    $candidate = Get-ChildItem 'C:\Program Files\Eclipse Adoptium\jdk-17*\bin\java.exe' -ErrorAction SilentlyContinue | Select-Object -First 1
    if (!$candidate) { throw 'Java runtime not found.' }
    & $candidate.FullName -cp out Main
}
