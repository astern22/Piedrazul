# Esquema CI/CD (RNF4)

Pipeline en GitHub Actions: `.github/workflows/ci.yml`. Se ejecuta en cada push a `develop`,
`master`/`main`, `feat/**` y `CI/CD`, en cada pull request hacia `develop`/`master`/`main`, y a mano
(`workflow_dispatch`). Un push nuevo cancela la ejecución anterior de la misma rama.

```mermaid
flowchart LR
    dev([Push / Pull request]) --> be[Backend<br/>unitarias + integración<br/>Testcontainers + JaCoCo]
    dev --> fe[Frontend<br/>Vitest + build]
    fe --> acc[Aceptación<br/>Playwright HU RF1–RF7]
    be --> sys[Sistema<br/>docker compose<br/>Keycloak + BD + backend + Nginx<br/>Playwright]
    acc --> sys
    sys -. rama principal .-> cd[CD: despliegue en la nube<br/>pendiente]
```

| Etapa | Job | Falla el pipeline si… | Artefactos |
|---|---|---|---|
| Integración continua | `backend` | una prueba unitaria o de integración falla, o la app no arranca contra el esquema real | reportes Surefire y cobertura JaCoCo |
| Integración continua | `frontend` | falla Vitest o el build de producción | — |
| Pruebas automáticas | `aceptacion` | algún criterio de aceptación no se cumple en el navegador | reporte HTML de Playwright |
| Pruebas automáticas | `sistema` | el stack no levanta o el flujo real (login Keycloak → agendar → historial → cancelar) falla | reporte de Playwright y logs de los contenedores |
| Despliegue continuo | `deploy` (pendiente) | — | se agregará al configurar el proveedor en la nube |
