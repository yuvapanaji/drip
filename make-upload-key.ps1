# Creates your private "upload key" for Google Play (run this ONCE, ever).
# Run from PowerShell in the Drip folder:   powershell -ExecutionPolicy Bypass -File .\make-upload-key.ps1
#
# The key is saved OUTSIDE OneDrive in %USERPROFILE%\DripKeys. Back up that folder (e.g. to a USB stick)
# and keep the password safe. Google Play keeps the real app-signing key, so a lost upload key can be
# reset through Play Console support, but it is a hassle.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$keytool = Join-Path $env:USERPROFILE 'Android\jdk17\bin\keytool.exe'
$dir = Join-Path $env:USERPROFILE 'DripKeys'
$jks = Join-Path $dir 'drip-upload.jks'

if (Test-Path $jks) {
    Write-Host "You already have an upload key at $jks. Nothing changed." -ForegroundColor Yellow
    exit 0
}
New-Item -ItemType Directory -Force $dir | Out-Null

function Read-Plain([string]$prompt) {
    $secure = Read-Host -AsSecureString $prompt
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}

Write-Host ""
Write-Host "Choose a password for your upload key (at least 8 characters)." -ForegroundColor Cyan
Write-Host "Write it down somewhere safe: you need it for every Play Store update."
$pw = Read-Plain "Password"
$pw2 = Read-Plain "Type the same password again"
if ($pw -ne $pw2) { Write-Host "The two passwords were different. Run the script again." -ForegroundColor Red; exit 1 }
if ($pw.Length -lt 8) { Write-Host "Please use at least 8 characters. Run the script again." -ForegroundColor Red; exit 1 }
$name = Read-Host "Your name or studio name (shown inside the key, e.g. Srini)"
if ([string]::IsNullOrWhiteSpace($name)) { $name = 'Drip' }

& $keytool -genkeypair -keystore $jks -storetype PKCS12 -alias upload -keyalg RSA -keysize 2048 -validity 10000 `
    -storepass $pw -keypass $pw -dname "CN=$name"
if ($LASTEXITCODE -ne 0) { Write-Host "Creating the key failed." -ForegroundColor Red; exit 1 }

# Tell the build where the key is. This file stays on your PC (it is listed in .gitignore).
$storePath = $jks -replace '\\', '/'
@"
storeFile=$storePath
storePassword=$pw
keyAlias=upload
keyPassword=$pw
"@ | Set-Content -Encoding ascii (Join-Path $PSScriptRoot 'keystore.properties')

Write-Host ""
Write-Host "Done! Your upload key is in $dir" -ForegroundColor Green
Write-Host "Back up that folder now. Next, run build-release.ps1 to make the Play Store file."
