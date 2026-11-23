# Ejecutar UNA vez con la carpeta mesa-regia-backend abierta en PowerShell.
# Inicia solamente mr-seguridad-service para crear la cuenta, y no exporta
# la contrasena inicial a los otros ocho microservicios.
param([string]$Usuario = 'admin')
$ErrorActionPreference = 'Stop'
$backend = Join-Path $PSScriptRoot 'mesa-regia-backend'
# Permite colocar el script en la raíz del proyecto, o directamente en mesa-regia-backend.
if (-not (Test-Path (Join-Path $backend 'pom.xml'))) { $backend = $PSScriptRoot }
if (-not (Test-Path (Join-Path $backend 'pom.xml'))) { throw 'No se encontró pom.xml de mesa-regia-backend' }
$cred = Join-Path $backend 'CREDENCIALES_BD_MR.cmd'
if (-not (Test-Path $cred)) { throw "Falta $cred" }
$segura = Read-Host "Contraseña inicial para $Usuario" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura)
try {
    $env:MR_BOOTSTRAP_ADMIN_USER = $Usuario
    $env:MR_BOOTSTRAP_ADMIN_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    Push-Location $backend
    try {
        & cmd.exe /c 'call "CREDENCIALES_BD_MR.cmd" && set "SPRING_PROFILES_ACTIVE=local" && call ".\mvnw.cmd" -pl mr-seguridad-service spring-boot:run'
    } finally { Pop-Location }
} finally {
    if ($ptr -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
    Remove-Item Env:MR_BOOTSTRAP_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:MR_BOOTSTRAP_ADMIN_USER -ErrorAction SilentlyContinue
}
