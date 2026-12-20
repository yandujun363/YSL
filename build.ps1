$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$version = (Select-String -Path "src\main\java\ysl\core\Version.java" -Pattern 'VERSION = "([^"]+)"').Matches[0].Groups[1].Value

if (Test-Path build) { Remove-Item -Recurse -Force build }
if (Test-Path dist\YSL.jar) { Remove-Item -Force dist\YSL.jar }
if (Test-Path dist\YSL.exe) { Remove-Item -Force dist\YSL.exe }
New-Item -ItemType Directory -Path build\classes, build\fat, dist -Force | Out-Null

$sources = Get-ChildItem -Path src\main\java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -cp "libs\*" -d build\classes $sources
Copy-Item -Path (Join-Path build "classes\*") -Destination build\fat -Recurse -Force

Push-Location build\fat
try {
    Get-ChildItem ..\..\libs\*.jar | ForEach-Object { jar xf $_.FullName }
}
finally {
    Pop-Location
}

Get-ChildItem build\fat -Recurse -Filter module-info.class | Remove-Item -Force
if (Test-Path build\fat\META-INF) {
    Get-ChildItem build\fat\META-INF -File | Where-Object {
        $_.Name -eq "MANIFEST.MF" -or $_.Extension -in ".SF", ".DSA", ".RSA"
    } | Remove-Item -Force
}
New-Item -ItemType Directory -Path build\fat\META-INF\ysl -Force | Out-Null
Copy-Item LICENSE, THIRD_PARTY_NOTICES.md build\fat\META-INF\ysl\ -Force
Copy-Item licenses\Apache-2.0.txt build\fat\META-INF\ysl\ -Force
if (Test-Path README.md) { Copy-Item README.md build\fat\META-INF\ysl\ -Force }

@"
Manifest-Version: 1.0
Main-Class: ysl.Main
Implementation-Title: YSL (YuanShen Launcher)
Implementation-Version: $version
Implementation-Vendor: YSL contributors
Multi-Release: true
"@ | Set-Content -Path build\MANIFEST.MF -Encoding ASCII

Push-Location build\fat
try {
    jar --create --file ..\..\dist\YSL.jar --manifest ..\MANIFEST.MF .
}
finally {
    Pop-Location
}
Write-Host "Built dist\YSL.jar ($version)"

$go = Get-Command go -ErrorAction SilentlyContinue
if ($go) {
    go build -trimpath -ldflags "-H=windowsgui -s -w" -o dist\YSL.exe packaging\wrapper\main.go
    Write-Host "Built dist\YSL.exe"
} else {
    Write-Host "未找到 Go，跳过 dist\YSL.exe；可直接运行 dist\YSL.jar。"
}

