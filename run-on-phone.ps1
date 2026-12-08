# Builds the developer copy ("Drip Dev") and installs it on every phone (or emulator) connected to this PC, then opens it.
# (For automatic updates from GitHub, install "Drip Beta" instead: see README.md.)
# Run from PowerShell:   powershell -ExecutionPolicy Bypass -File .\run-on-phone.ps1
$ErrorActionPreference = 'Stop'

$env:JAVA_HOME = Join-Path $env:USERPROFILE 'Android\jdk17'
$env:ANDROID_HOME = Join-Path $env:USERPROFILE 'Android\sdk'
$adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
Set-Location $PSScriptRoot

$serials = @(& $adb devices | Select-String "`tdevice$" | ForEach-Object { ($_ -split "`t")[0] })
if ($serials.Count -eq 0) {
    Write-Host ""
    Write-Host "No phone found." -ForegroundColor Yellow
    Write-Host "1. Plug your phone in with a USB cable."
    Write-Host "2. On the phone, tap 'Allow USB debugging' if asked."
    Write-Host "3. Run this script again."
    & $adb devices
    exit 1
}

Write-Host "Building and installing Drip on: $($serials -join ', ')"
& .\gradlew.bat installPlayDebug --console=plain
if ($LASTEXITCODE -ne 0) {
    Write-Host "Build failed. Copy the red text above and send it to Claude." -ForegroundColor Red
    exit 1
}

foreach ($s in $serials) {
    & $adb -s $s shell am start -n com.srini.drip.debug/com.srini.drip.MainActivity | Out-Null
}
Write-Host ""
Write-Host "Done! Drip Dev is open on your phone." -ForegroundColor Green
