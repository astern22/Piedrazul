# Resultados de seguridad (RNF2) - Piedra Azul

**Estado: correcciones aplicadas en la carpeta local. RNF2 INCOMPLETO: falta ejecutar OWASP ZAP, Nginx, backend y pruebas.**

El entorno de trabajo no tenia ZAP, Nginx, `node_modules` ni dependencias Maven (instalacion bloqueada; Docker sin daemon). **No hay reportes ZAP.** Nada se publico en el remoto. No se ejecuto `git status` en el equipo (sin acceso a terminal).

Version anterior: copia aislada de `c951775` clonada del repositorio. La carpeta local ya traia cambios sin subir (al menos `SecurityConfig.java`, `application.properties`, `pom.xml`, `nginx.conf`), que se conservaron.

Categorias segun OWASP Top 10:2025 (configuracion insegura era A05 en 2021).

## Hallazgos

| # | Hallazgo / OWASP | Antes | Correccion | Despues |
|---|---|---|---|---|
| H1 | Roles en POST de profesionales y especialidades. A01 Broken Access Control | Estatico: solo exigia autenticacion (`antes/analisis_estatico.txt`) | Reglas ADMIN para POST (ya estaban en local); se agregaron PUT/DELETE/PATCH de catalogos y parametros como defensa en profundidad | **Sin verificar en ejecucion** |
| H2 | Sin cabeceras de seguridad. A02 Security Misconfiguration | Estatico: 0 `add_header` | CSP limitada al origen de Keycloak (antes en local admitia cualquier http/https), nosniff, anti-iframe, Referrer-Policy, Permissions-Policy, COOP, CORP, sin version de Nginx, sin cabeceras duplicadas en el proxy | **Sin verificar con Nginx** |
| H3 | Sesion falsa con `?e2e=true`, almacenamiento o fallo del login. A07 Authentication Failures | Reproducido en arnes Node (`antes/autenticacion_simulada.txt`) | Solo con `DEV` + `VITE_E2E_AUTH=true`; eliminado el respaldo del `catch`; Playwright define la variable | Arnes Node: bloqueada en los casos de produccion (`despues/autenticacion_simulada.txt`). Falta navegador con el build |
| H4 | Logging DEBUG de Spring Security. A02 | Estatico | `WARN` por defecto (`LOG_LEVEL_SECURITY` para depurar); `show-sql` desactivado por defecto | Sin verificar en ejecucion |
| H5 | Regresion de la CSP local previa: bloqueaba `silent-check-sso.html` (restaurar sesion) | Chrome + emulador: bloqueado | `location` propia con hash del script y `frame-ancestors 'self'` | Chrome + emulador: funciona (`despues/csp_check_sso.txt`). H5 es funcional, no cuenta como hallazgo OWASP |

Actuator (revision de codigo): dependencia presente, solo se expone `health`, `show-details=never`, `permitAll` solo en `/actuator/health/**`. Sin verificar en ejecucion. Nginx no reenvia `/actuator`: consultar en el puerto 8080.

`Dockerfile` del frontend: `nginx.conf` ahora es plantilla (`/etc/nginx/templates/`) y recibe `KEYCLOAK_ORIGIN` desde `VITE_KEYCLOAK_URL`, que debe ser solo el origen, sin ruta ni barra final.

## Pruebas de regresion agregadas (NO ejecutadas ni compiladas)
- `frontend/src/keycloak.spec.js`
- `backend/src/test/java/co/edu/unicauca/piedrazul/security/SecurityConfigAccessTest.java`

## Comandos usados
- `git clone` + checkout de `c951775` (copia temporal)
- `node auth.mjs <copia>`: ejecuta `keycloak.js` y `handleLogin` con dobles
- `python3 csp.py <conf> silent-check-sso.html`: emulador de cabeceras + Chrome
- `mvn -o -B test ...` y `npm test`: fallaron por falta de dependencias

## Pendiente: ejecutar en el equipo (PowerShell, raiz del proyecto, Docker Desktop abierto)

```powershell
git status                                   # guardar la salida; no usar reset/clean/checkout
$ev = "$PWD\docs\seguridad\evidencias"
git status | Out-File "$ev\git_status.txt"

# ANTES: copia aislada. stop conserva los contenedores y datos actuales
git worktree add ..\piedrazul-antes c951775
docker compose stop
cd ..\piedrazul-antes
docker compose -p pzantes up -d --build
# Iniciar sesion como paciente1 en :3000; DevTools > Network > una peticion /api > copiar el token
$env:TOKEN = "<token>"
powershell -ExecutionPolicy Bypass -File ..\piedrazul\docs\seguridad\verificar.ps1 -Fase antes -Salida "$ev\antes"
# Capturar pantalla: ventana privada, http://localhost:3000/login?e2e=true y pulsar Ingresar
# Capturar pantalla: docker compose -p pzantes stop keycloak ; recargar /login sin parametros e Ingresar
docker compose -p pzantes stop
cd ..\piedrazul

# DESPUES
docker compose up -d --build                 # si se uso un .env, copiarlo tambien en la copia "antes"
$env:TOKEN = "<token nuevo>"
powershell -ExecutionPolicy Bypass -File docs\seguridad\verificar.ps1 -Fase despues -Salida "$ev\despues"
# Repetir las dos capturas. Verificar login, recarga (la sesion se mantiene), logout y consola sin errores CSP

# PRUEBAS
cd frontend; npm ci; npm test 2>&1 | Tee-Object "$ev\despues\npm_test.txt"; cd ..
cd backend; .\mvnw.cmd test 2>&1 | Tee-Object "$ev\despues\mvn_test.txt"; cd ..
npm install; npx playwright install chromium
npx playwright test 2>&1 | Tee-Object "$ev\despues\playwright.txt"   # cerrar antes lo que use el puerto 3000
```

Playwright levanta su propio servidor: ejecutar `docker compose stop` antes; si reutiliza el puerto 3000, la sesion simulada no se activa.

Criterios esperados despues: los tres POST con paciente responden 403; cabeceras presentes; `/actuator/health` 200 `UP`; `/actuator/env` no devuelve datos; `?e2e=true` y la caida de Keycloak no crean sesion. Con la version anterior, los POST con cuerpo vacio deberian responder algo distinto de 401/403.

Los reportes quedan en `evidencias/antes/zap-antes.html` y `evidencias/despues/zap-despues.html`. El baseline es pasivo: H1 y H3 se evidencian con las pruebas manuales.

## Otros pendientes
- Ejecutar todo lo anterior y reemplazar cada "Sin verificar" por el resultado real.
- Despliegue en Render (rama `deploy`): como sitio estatico no usa `nginx.conf`; configurar cabeceras alli. Esa rama tampoco tiene Actuator ni estas correcciones.
- HSTS: agregar donde se termine HTTPS (no aplica en HTTP local).
- Decidir si SCHEDULER y PROFESSIONAL deben poder modificar y borrar pacientes (hoy pueden por la regla de `/api/patients/**`; no se cambio).
- Secretos y contrasenas por defecto en el repositorio: no se cambiaron.
- Pasar este resumen y las evidencias reales al documento de arquitectura.
