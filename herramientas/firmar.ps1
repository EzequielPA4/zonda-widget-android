# Compila la versión firmada de ZONDA widget y la deja en descargas\zonda-widget.apk.
# Uso (desde la carpeta del proyecto):  powershell -ExecutionPolicy Bypass -File herramientas\firmar.ps1
# La contraseña se pide acá y vive solo mientras corre este script: no se guarda ni se escribe en ningún registro.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$keystore = if ($env:ZONDA_KEYSTORE) { $env:ZONDA_KEYSTORE } else { "$env:USERPROFILE\zonda-firma.jks" }
if (-not (Test-Path $keystore)) { throw "No encuentro la clave en $keystore" }

$secure = Read-Host "Contraseña de la clave de firma" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $env:ZONDA_KEYSTORE = $keystore
    $env:ZONDA_KEY_ALIAS = 'zonda'
    $env:ZONDA_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    $env:ZONDA_KEY_PASSWORD = $env:ZONDA_KEYSTORE_PASSWORD
    $env:JAVA_HOME = "$env:USERPROFILE\Android\jdk-17.0.21.1+2"
    & "$root\gradlew.bat" --no-daemon -q assembleRelease
    if ($LASTEXITCODE -ne 0) { throw "La compilación falló (¿contraseña equivocada?)" }
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    Remove-Item Env:ZONDA_KEYSTORE_PASSWORD, Env:ZONDA_KEY_PASSWORD -ErrorAction SilentlyContinue
}
New-Item -ItemType Directory -Force "$root\descargas" | Out-Null
Copy-Item "$root\app\build\outputs\apk\release\app-release.apk" "$root\descargas\zonda-widget.apk" -Force
Write-Host "Listo: descargas\zonda-widget.apk" -ForegroundColor Green
