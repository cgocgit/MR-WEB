# Ejecutar desde M:\ (mesa-regia-backend). Seguridad debe estar detenido.
$ErrorActionPreference = 'Stop'
if (!(Test-Path '.\mvnw.cmd') -or !(Test-Path '.\CREDENCIALES_BD_MR.cmd')) {
  throw 'Ejecuta este script desde M:\, donde estén mvnw.cmd y CREDENCIALES_BD_MR.cmd.'
}
$consulta = Read-Host 'Contraseña para cp016_supervisor (SUPERVISOR)' -AsSecureString
$gestion = Read-Host 'Contraseña para cp016_ventas (USER)' -AsSecureString
$b1 = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($consulta)
$b2 = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($gestion)
try {
  $env:MR_CP016_PASSWORD_CONSULTA = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($b1)
  $env:MR_CP016_PASSWORD_GESTION = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($b2)
  Write-Host 'Iniciando MS Seguridad para registrar las dos cuentas. Al ver Started, detén con Ctrl+C.'
  & cmd.exe /c 'call "CREDENCIALES_BD_MR.cmd" && set "SPRING_PROFILES_ACTIVE=local" && call ".\mvnw.cmd" -pl mr-seguridad-service spring-boot:run'
} finally {
  [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($b1)
  [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($b2)
  Remove-Item Env:MR_CP016_PASSWORD_CONSULTA -ErrorAction SilentlyContinue
  Remove-Item Env:MR_CP016_PASSWORD_GESTION -ErrorAction SilentlyContinue
}
