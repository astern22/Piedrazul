# Informe de seguridad con OWASP ZAP (RNF2) - Piedra Azul

**Herramienta:** OWASP ZAP (Automation Framework, escaneo *baseline*: araña + análisis pasivo)
contra el frontend desplegado con docker compose (`http://host.docker.internal:3000`).
**Evidencias:** `evidencias/antes/zap-antes.html|json` y `evidencias/despues/zap-despues.html|json`
(configuración en `zap.yaml` de cada carpeta). Fecha del escaneo: 30-nov-2026.

## Resumen

| | Medio | Bajo | Informativo | Total |
|---|---|---|---|---|
| Antes de las correcciones | 2 | 6 | 2 | 10 |
| Después de las correcciones | 1 | 1 | 2 | 4 |

## Vulnerabilidades encontradas y corregidas

| # | Alerta de ZAP (riesgo) | OWASP Top 10 (2021) | Corrección aplicada | Estado tras el re-escaneo |
|---|---|---|---|---|
| V1 | *Content Security Policy (CSP) Header Not Set* (Medio) | A05 Security Misconfiguration | `nginx.conf`: CSP restrictiva (`default-src 'self'`, `script-src 'self'`, `object-src 'none'`, `frame-ancestors 'none'`); solo se permite el origen de Keycloak en `connect-src`, `frame-src` y `form-action` | Corregida. Queda la alerta menor *CSP: style-src unsafe-inline* (ver riesgos aceptados) |
| V2 | *Missing Anti-clickjacking Header* (Medio) | A05 Security Misconfiguration | `X-Frame-Options: DENY` + `frame-ancestors 'none'` | Corregida |
| V3 | *X-Content-Type-Options Header Missing* (Bajo) | A05 Security Misconfiguration | `X-Content-Type-Options: nosniff` | Corregida |
| V4 | *Server Leaks Version Information* (Bajo) | A05 Security Misconfiguration | `server_tokens off` en Nginx | Corregida |
| V5 | *Permissions Policy Header Not Set* (Bajo) | A05 Security Misconfiguration | `Permissions-Policy: geolocation=(), microphone=(), camera=()` | Corregida |
| V6 | *Cross-Origin-Opener-Policy* / *Cross-Origin-Resource-Policy* ausentes (Bajo) | A05 Security Misconfiguration | `Cross-Origin-Opener-Policy: same-origin`, `Cross-Origin-Resource-Policy: same-origin` | Corregidas |

Las cabeceras resultantes están en `evidencias/despues/cabeceras-nginx.txt`.

## Hallazgos adicionales (revisión manual, complementan a ZAP)

| # | Hallazgo | OWASP | Corrección | Cómo se verifica |
|---|---|---|---|---|
| H1 | Escrituras sobre profesionales, especialidades y parámetros solo exigían estar autenticado | A01 Broken Access Control | `SecurityConfig`: POST/PUT/PATCH/DELETE de catálogos y parámetros solo para ADMIN | `SecurityConfigAccessTest` y `AppointmentLifecycleIntegrationTest#security_RolesAreEnforced` |
| H2 | Sesión simulada activable con `?e2e=true` en producción | A07 Identification and Authentication Failures | Solo existe con `DEV` + `VITE_E2E_AUTH=true` (servidor de pruebas) | `keycloak.spec.js` |
| H3 | `PUT /api/appointments/{id}` recibía la entidad JPA completa (asignación masiva: cambiar estado u horario saltándose las reglas) | A01 / A04 Insecure Design | DTO de entrada y mismas reglas que al agendar | `AppointmentControllerTest`, pruebas de integración |
| H4 | Errores inesperados respondían con detalles internos o con 500 ante JSON mal formado | A05 | `GlobalExceptionHandler`: mensaje genérico, log interno y 400 para cuerpos inválidos | `AuthControllerTest`, `PatientControllerTest` |
| H5 | Exportación CSV vulnerable a inyección de fórmulas en Excel | A03 Injection | `csv.js` neutraliza celdas que empiezan por `= + - @` | `csv.spec.js` |
| H6 | Login propio con secreto JWT escrito en el código (código muerto tras migrar a Keycloak) | A02 Cryptographic Failures | Se retiró `JwtService`, su filtro y la dependencia `jjwt`; solo se aceptan tokens firmados por Keycloak | `HexagonalArchitectureTest` / revisión de dependencias |

## Riesgos aceptados (alertas que permanecen)

- **CSP: style-src 'unsafe-inline'** (Medio): Vue aplica estilos en línea (`:style`) en el gráfico de
  reportes y en algunos componentes. Quitarlo rompería la interfaz; el riesgo es bajo porque
  `script-src` no permite scripts en línea.
- **Cross-Origin-Embedder-Policy** (Bajo): activarlo bloquearía la carga de las fuentes de Google
  y el iframe de Keycloak (`silent-check-sso`).
- **Modern Web Application / Storable and Cacheable Content** (Informativo): describen una SPA;
  no son vulnerabilidades.

## Cómo repetir el escaneo

```powershell
docker compose up -d --build
docker run --rm -v "${PWD}\docs\seguridad\evidencias\despues:/zap/wrk" `
  ghcr.io/zaproxy/zaproxy:stable zap.sh -cmd -autorun /zap/wrk/zap.yaml
```
