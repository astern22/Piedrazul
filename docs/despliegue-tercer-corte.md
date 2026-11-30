# Despliegue del tercer corte

El Blueprint `render.yaml` crea dos servicios Docker vinculados a `entrega-tercer-corte`. GitHub Actions ejecuta Maven, Vitest y Playwright. Render usa el modo After CI Checks Pass para promover revisiones con comprobaciones satisfactorias.

## Dependencias del entorno

- PostgreSQL con una base vacía dedicada al entorno. Ejecuta `db/render-schema.sql` una vez, conectado con el usuario de la aplicación. El script crea el esquema, sus restricciones y los catálogos iniciales. Una instalación que ya tiene el esquema requiere su proceso de migración.
- Keycloak disponible por HTTPS, con el realm `piedrazul`, los cuatro roles de la aplicación y los clientes `piedrazul-frontend` y `piedrazul-backend`. En el cliente público habilita el flujo estándar y restringe las URI de retorno, las URI posteriores al cierre de sesión y el origen web al frontend publicado. El cliente confidencial necesita los permisos de gestión de usuarios y asignación de los roles de la aplicación. Usa cuentas independientes de las del entorno local.
- En Render asigna la URL JDBC y las credenciales de PostgreSQL solo al servicio API. Configura también el emisor, el endpoint JWKS y los datos del cliente confidencial. Para el frontend, `VITE_KEYCLOAK_URL` y `BACKEND_ORIGIN` son orígenes HTTPS, sin ruta ni barra final. Si creas los servicios por primera vez, verifica el origen asignado al backend antes de configurar el frontend.

## Verificación

La API debe responder HTTP 200 con estado UP en `/actuator/health`. En el frontend prueba el login, la recarga de una ruta protegida y el cierre de sesión. Las solicitudes `/auth/` y `/api/` pasan por Nginx. Para un backend HTTPS, Nginx valida su certificado.

La verificación local de RF6 y RF7 se reproduce con `node e2e/tercer-corte.live.mjs` en la raíz, con Docker levantado, Chromium de Playwright instalado y la base sintética inicial del repositorio. Por defecto usa `http://localhost:3000`. El registro y las capturas quedan en `test-results/tercer-corte`.
