# Builds the signed Play Store bundle (.aab) and puts it in the "release" folder.
# Run from PowerShell in the Drip folder:   powershell -ExecutionPolicy Bypass -File .\build-release.ps1
# Before the first time, run make-upload-key.ps1 once.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$env:JAVA_HOME = Join-Path $env:USERPROFILE 'Android\jdk17'
$env:ANDROID_HOME = Join-Path $env:USERPROFILE 'Android\sdk'

if (-not (Test-Path 'keystore.properties')) {
    Write-Host "No upload key yet. Run make-upload-key.ps1 first." -ForegroundColor Yellow
    exit 1
}

Write-Host "Building the release bundle. This can take 5-15 minutes..."
& .\gradlew.bat :engine:test bundlePlayRelease --console=plain
if ($LASTEXITCODE -ne 0) {
    Write-Host "Build failed. Copy the red text above and send it to Claude." -ForegroundColor Red
    exit 1
}

$version = (Select-String -Path 'app\build.gradle.kts' -Pattern 'versionName = "(.+)"').Matches[0].Groups[1].Value
New-Item -ItemType Directory -Force 'release' | Out-Null
$out = "release\drip-$version.aab"
Copy-Item 'app\build\outputs\bundle\playRelease\app-play-release.aab' $out -Force
# Crash-report decoder for Play Console (App bundle explorer > Downloads > De-obfuscation file).
Copy-Item 'app\build\outputs\mapping\playRelease\mapping.txt' "release\mapping-$version.txt" -Force

Write-Host ""
Write-Host "Done! Upload this file to Google Play Console:" -ForegroundColor Green
Write-Host "  $((Resolve-Path $out).Path)"
explorer.exe (Resolve-Path 'release').Path
