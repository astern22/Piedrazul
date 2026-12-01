# Solicitudes de cambio del cliente - Tercer corte 2026.2

## CR-01. Regla de cancelación configurable

| Campo | Detalle |
|---|---|
| **Grupo / empresa** | Piedra Azul |
| **Cambio (CR-xx)** | CR-01 - El administrador define con cuántas horas de anticipación un paciente puede cancelar (48 h por defecto) y la justificación se elige de una lista (Viaje, Salud, Trabajo u Otro con texto). |
| **Módulos, capas y clases afectados** | **appointments**: dominio (nuevo), aplicación (`AppointmentService`) y presentación (`AppointmentController`). **scheduling** (parámetros del sistema): aplicación, persistencia y presentación. Base de datos (`system_settings`). Frontend: modal de cancelación (`AppointmentsView`) y pantalla de horarios (`SchedulingView`). |
| **Clases nuevas y clases modificadas** | Nuevas: `CancellationPolicy`, `CancellationReason` (dominio), `CancellationPolicyRequest/Response`, `db/upgrade.sql`, `utils/cancellation.js`. Modificadas: `AppointmentService` (`cancelAppointment` y `cancelAppointmentAsStaff`), `AppointmentController`, `CancelAppointmentRequest` (+`detail`), `SystemSettingsEntity` (+`cancellationNoticeHours`), `SystemSettingsService`, `SystemSettingsController`, `init.sql`, `render-schema.sql`, `appointment.service.js`, `settings.service.js`, `AppointmentsView.vue`, `SchedulingView.vue`. |
| **Patrones o principios que facilitaron el cambio (o que faltaron)** | La regla de los 2 días estaba quemada en el servicio (`ChronoUnit.DAYS ... < 2`). Se sacó al dominio como **objeto valor** `CancellationPolicy` (horas configurables) y los motivos como **enum** `CancellationReason` con su propia regla («Otro» exige texto). El plazo se guarda en los **parámetros del sistema** que ya existían (ventana de agendamiento) y se lee en cada cancelación, por eso aplica **sin volver a desplegar**. **Faltó**: el módulo de citas aún no es hexagonal (el servicio usa la entidad JPA), así que la regla se aplica desde el servicio y no desde un agregado `Appointment`; el reloj se fijó con `Clock` para poder probar la regla. |
| **Pruebas agregadas o modificadas** | Unitarias: `CancellationPolicyTest` (10 plazos distintos, límites, motivos de la lista), `AppointmentServiceTest` (motivo de la lista, «Otro», fuera de plazo con mensaje, **la nueva política aplica de inmediato**, personal sin plazo, libera la franja), `SystemSettingsServiceTest`, `SystemSettingsControllerTest`, `AppointmentControllerTest`, `cancellation.spec.js`, `appointment.service.spec.js`, `settings.service.spec.js`. Aceptación (Playwright): E2E-03 y E2E-04 en `appointments-lifecycle.spec.js`, y la cancelación del personal en `cambios-tercer-corte.spec.js`. |
| **Rama / pull request y commits** | Rama `feature/cambios-tercer-corte` → PR a `develop` · commit `feat(CR-01): regla de cancelacion configurable` |
| **Tiempo invertido (horas)** | _(completar)_ |

## CR-02. Nuevo formato de exportación

| Campo | Detalle |
|---|---|
| **Grupo / empresa** | Piedra Azul |
| **Cambio (CR-xx)** | CR-02 - Exportar las citas de una fecha y un médico también en Excel (.xlsx) o PDF, además del CSV. |
| **Módulos, capas y clases afectados** | Solo el frontend: utilidades de exportación y la pantalla de citas. El backend no cambió: los tres formatos usan el mismo endpoint de listado (`GET /api/appointments/list`). |
| **Clases nuevas y clases modificadas** | Nuevas (`frontend/src/utils/export/`): `AppointmentExporter` (estrategia base), `CsvExporter`, `ExcelExporter`, `PdfExporter`, `ExporterFactory`, `appointmentTable.js` (columnas comunes), `download.js`. Modificada: `AppointmentsView.vue` (selector de formato y botón *Exportar*). Dependencias: `exceljs`, `jspdf`, `jspdf-autotable` (se cargan solo al exportar). |
| **Patrones o principios que facilitaron el cambio (o que faltaron)** | **Strategy**: cada formato es una clase con `createBlob()`. **Factory** con registro: la pantalla pide `exporterFactory.create(formato)` y no conoce las clases concretas. **Abierto/cerrado**: agregar un formato es crear una clase y registrarla (una prueba agrega JSON sin tocar nada más). Una sola tabla de columnas (`toAppointmentTable`) garantiza los mismos datos en todos los formatos, y `CsvExporter` reutiliza el generador original para que el CSV no cambie. |
| **Pruebas agregadas o modificadas** | Unitarias: `exporters.spec.js` (formatos disponibles, formato desconocido, agregar un formato nuevo, CSV idéntico al anterior, Excel con las mismas columnas y filas, PDF válido con los datos). Aceptación (Playwright): `cambios-tercer-corte.spec.js` CA1-CA3 con descarga real de .csv, .xlsx y .pdf. |
| **Rama / pull request y commits** | Rama `feature/cambios-tercer-corte` → PR a `develop` · commit `feat(CR-02): exportar citas a Excel (.xlsx) y PDF ademas de CSV` |
| **Tiempo invertido (horas)** | _(completar)_ |

## «Si mañana el cliente pide otro cambio parecido, ¿qué tocarían?»

- **Otro formato (por ejemplo Word):** una clase `WordExporter extends AppointmentExporter` y una línea en `ExporterFactory`. Nada más.
- **Otro motivo de cancelación:** un valor en el enum `CancellationReason`; el formulario recibe la lista del backend.
- **Otra regla configurable (por ejemplo, máximo de citas por paciente):** una columna en `system_settings`, un método en `SystemSettingsService` y un objeto valor en el dominio de citas, igual que `CancellationPolicy`.
