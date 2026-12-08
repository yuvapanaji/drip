# One-time setup for automatic "Drip Beta" updates from GitHub. Run ONCE:
#   powershell -ExecutionPolicy Bypass -File .\setup-ota.ps1
#
# What it does:
#  1. Creates a private signing key for Drip Beta in %USERPROFILE%\DripKeys (you choose the password).
#     Every update must be signed with this same key, so back up that folder.
#  2. Saves the key + password as encrypted "secrets" in your GitHub repo (only GitHub's build robot can read them).
#  3. Starts the first build. A few minutes later the app appears under Releases on GitHub.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$repo = 'yuvapanaji/drip'
$keytool = Join-Path $env:USERPROFILE 'Android\jdk17\bin\keytool.exe'
$dir = Join-Path $env:USERPROFILE 'DripKeys'
$jks = Join-Path $dir 'drip-beta.jks'

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    Write-Host "The GitHub tool (gh) isn't installed. Ask Claude for help." -ForegroundColor Red
    exit 1
}

function Read-Plain([string]$prompt) {
    $secure = Read-Host -AsSecureString $prompt
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}

Write-Host ""
if (Test-Path $jks) {
    Write-Host "You already have a Drip Beta key at $jks." -ForegroundColor Yellow
    Write-Host "Type its password so it can be (re)saved to GitHub."
    $pw = Read-Plain "Password"
} else {
    New-Item -ItemType Directory -Force $dir | Out-Null
    Write-Host "Choose a password for the Drip Beta signing key (at least 8 characters)." -ForegroundColor Cyan
    $pw = Read-Plain "Password"
    $pw2 = Read-Plain "Type the same password again"
    if ($pw -ne $pw2) { Write-Host "The two passwords were different. Run the script again." -ForegroundColor Red; exit 1 }
    if ($pw.Length -lt 8) { Write-Host "Please use at least 8 characters. Run the script again." -ForegroundColor Red; exit 1 }
    & $keytool -genkeypair -keystore $jks -storetype PKCS12 -alias ota -keyalg RSA -keysize 2048 -validity 10000 `
        -storepass $pw -keypass $pw -dname "CN=Drip Beta"
    if ($LASTEXITCODE -ne 0) { Write-Host "Creating the key failed." -ForegroundColor Red; exit 1 }
    Write-Host "Key created in $dir. Back up that folder!" -ForegroundColor Green
}

# Check the password actually opens the key before sending anything to GitHub.
& $keytool -list -keystore $jks -storepass $pw -alias ota *> $null
if ($LASTEXITCODE -ne 0) { Write-Host "That password doesn't open the key. Run the script again." -ForegroundColor Red; exit 1 }

Write-Host "Saving the key to GitHub secrets for $repo ..."
$b64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($jks))
$b64 | gh secret set OTA_KEYSTORE_BASE64 --repo $repo
if ($LASTEXITCODE -ne 0) { Write-Host "Couldn't save the key to GitHub. Is 'gh' signed in? Run: gh auth login" -ForegroundColor Red; exit 1 }
$pw | gh secret set OTA_STORE_PASSWORD --repo $repo
if ($LASTEXITCODE -ne 0) { Write-Host "Couldn't save the password to GitHub." -ForegroundColor Red; exit 1 }

Write-Host "Starting the first Drip Beta build on GitHub..."
gh workflow run beta.yml --repo $repo --ref main
Write-Host ""
Write-Host "All set! In about 5-10 minutes the first Drip Beta will be ready at:" -ForegroundColor Green
Write-Host "  https://github.com/$repo/releases/latest"
Write-Host "Open that link on your phone, download drip.apk and install it (allow your browser to install apps)."
Write-Host "After that, every push to main shows an 'Update' card inside Drip Beta."
