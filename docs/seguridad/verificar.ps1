# Verificacion de seguridad SOLO contra el entorno local de pruebas.
# Uso (desde la raiz del proyecto, con la pila levantada):
#   $env:TOKEN = "<access token de paciente1, sin la palabra Bearer>"
#   powershell -ExecutionPolicy Bypass -File <ruta>\verificar.ps1 -Fase antes -Salida <carpeta absoluta>
param(
  [Parameter(Mandatory)][ValidateSet('antes','despues')][string]$Fase,
  [Parameter(Mandatory)][string]$Salida
)
New-Item -ItemType Directory -Force $Salida | Out-Null
$Salida = (Resolve-Path $Salida).Path

function Guardar($archivo, $titulo, [scriptblock]$cmd) {
  "## $titulo  ($(Get-Date -Format s))" | Tee-Object -FilePath "$Salida\$archivo" -Append
  & $cmd 2>&1 | Out-String | Tee-Object -FilePath "$Salida\$archivo" -Append
}

foreach ($u in 'http://localhost:3000/', 'http://localhost:3000/silent-check-sso.html') {
  Guardar 'cabeceras_nginx.txt' "GET $u" { curl.exe -s -D - -o NUL $u }
}
Guardar 'actuator.txt' 'GET /actuator/health' { curl.exe -s -i http://localhost:8080/actuator/health }
Guardar 'actuator.txt' 'GET /actuator/env (no debe exponerse)' { curl.exe -s -i http://localhost:8080/actuator/env }

# Cuerpo vacio a proposito: no crea datos. 403 = bloqueado por rol.
# Otro codigo distinto de 401/403 = la autorizacion dejo pasar al paciente.
if ($env:TOKEN) {
  $cuerpo = "$env:TEMP\vacio.json"; '{}' | Set-Content -Encoding ascii $cuerpo
  foreach ($r in '/api/professionals', '/api/professionals/register', '/api/specialties') {
    Guardar 'roles_paciente.txt' "POST $r con token de paciente" {
      curl.exe -s -i -X POST "http://localhost:8080$r" -H "Authorization: Bearer $env:TOKEN" -H "Content-Type: application/json" --data-binary "@$cuerpo"
    }
  }
} else { Write-Warning 'Sin $env:TOKEN: se omite la prueba de roles.' }

# Escaneo pasivo de ZAP (baseline). -I: las alertas no hacen fallar el comando.
docker run --rm -v "${Salida}:/zap/wrk:rw" ghcr.io/zaproxy/zaproxy:stable zap-baseline.py `
  -t http://host.docker.internal:3000 -r "zap-$Fase.html" -J "zap-$Fase.json" -I 2>&1 |
  Tee-Object -FilePath "$Salida\zap-$Fase-consola.txt"
