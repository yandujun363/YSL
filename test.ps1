$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

if (Test-Path build\classes) { Remove-Item -Recurse -Force build\classes }
if (Test-Path build\test-classes) { Remove-Item -Recurse -Force build\test-classes }
New-Item -ItemType Directory -Path build\classes, build\test-classes -Force | Out-Null

$mainSources = Get-ChildItem -Path src\main\java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$testSources = Get-ChildItem -Path src\test\java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -cp "libs\*" -d build\classes $mainSources
javac --release 17 -encoding UTF-8 -cp "build\classes;libs\*" -d build\test-classes $testSources
java -Djava.awt.headless=true -cp "build\classes;build\test-classes;libs\*" ysl.SelfTest

