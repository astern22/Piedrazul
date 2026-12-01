# Pirámide de pruebas (RNF3)

| Nivel | Qué prueba | Herramientas | Dónde | Cómo se ejecuta |
|---|---|---|---|---|
| **Unitarias** (base) | Reglas del dominio, casos de uso con puertos simulados, controladores, utilidades del frontend | JUnit 5, Mockito, MockMvc *standalone*, Vitest | `backend/src/test/java/**/domain`, `**/application`, `**/infrastructure/web`; `frontend/src/**/*.spec.js` | `cd backend && ./mvnw test` · `cd frontend && npm test` |
| **Integración** | La API real de punta a punta dentro del backend: HTTP → seguridad (roles de Keycloak) → casos de uso → adaptadores JPA → **PostgreSQL 16 real** con el esquema y los datos de `postgres-init/init.sql` | Spring Boot Test, Testcontainers, MockMvc con Spring Security | `backend/src/test/java/.../integration` | `./mvnw verify` (necesita Docker; sin Docker se omiten) |
| **Aceptación** | Criterios de aceptación de las historias de usuario RF1–RF7 desde el navegador, con el rol que exige cada historia | Playwright (API simulada para resultados deterministas) | `e2e/acceptance/historias-usuario.spec.js`, `e2e/appointments-lifecycle.spec.js` | `npx playwright test` |
| **Sistema** (cima) | El sistema desplegado como caja negra: login real en Keycloak, Nginx, backend, base de datos | Playwright + docker compose | `e2e/system/flujo-citas-sistema.spec.js` | `docker compose up -d --build` y `npx playwright test -c playwright.system.config.js` |

Todas corren en el pipeline de GitHub Actions (`.github/workflows/ci.yml`) en cada push y pull request.
La cobertura del backend (JaCoCo) queda en `backend/target/site/jacoco/index.html` y como artefacto del CI.

## Trazabilidad con los requisitos del tercer corte

| Requisito | Unitarias | Integración | Aceptación | Sistema |
|---|---|---|---|---|
| RF1 Listar citas de un médico en una fecha | `AppointmentQueryServiceTest` | `rf1_rf4_SchedulerListsTheDayOfTheProfessionalWithPatientData` | RF1 CA1–CA3 | — |
| RF2 Agendar cita por la web | `AppointmentTest`, `AppointmentCommandServiceTest`, `BookingRulesServiceTest`, `AvailableSlotServiceTest` | `rf2_*` (franjas, conflicto 409, franja inválida) | E2E-01, E2E-02 | SIS-01 |
| RF3 Configurar parámetros de agendamiento | `SchedulingDomainTest`, `WeeklyAvailabilityAndSettingsServiceTest` | `rf3_AdminConfiguresBookingWindowAndWeeklyAvailability` | RF3 CA1–CA2 | — |
| RF4 Exportar a CSV | `csv.spec.js` | `rf1_rf4_*` (datos que alimentan el CSV) | RF4 CA1–CA3 (descarga real del archivo) | — |
| RF5 Historial por cédula | `AppointmentQueryServiceTest#history_*` | `rf5_ProfessionalConsultsHistoryByDocument` | RF5 CA1, CA3, CA4 | SIS-02 |
| RF6 Cancelar con 2 días y justificación | `AppointmentTest#cancel_*`, `AppointmentCommandServiceTest#cancel*` | `rf6_*`, `schedulerCancels*` | E2E-03, RF6 personal | SIS-03 |
| RF7 Reporte gráfico por mes y médico | `AppointmentReportServiceTest`, `reportChart.spec.js` | `rf7_ReportCountsTheAppointmentForItsMonth` | RF7 CA1–CA2 | SIS-02 |
| RNF1 JWT / Keycloak | `KeycloakJwtAuthenticationConverterTest`, `SecurityConfigAccessTest` | `security_RolesAreEnforced` | Seguridad en la interfaz | SIS-04 (login real) |
| RNF Modificabilidad (hexagonal) | `HexagonalArchitectureTest` | — | — | — |

## Notas

- Las pruebas usan un reloj fijo (`Clock`) o fechas relativas a hoy, así no caducan con el tiempo.
- Las de integración y sistema dejan los datos como estaban (cancelan lo que crean y restauran
  la ventana de agendamiento), así se pueden repetir sobre la misma base.
