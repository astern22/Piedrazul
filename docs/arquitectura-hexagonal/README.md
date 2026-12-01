# Arquitectura hexagonal (puertos y adaptadores)

El backend es un **monolito modular**: cada módulo de negocio (`appointments`, `patients`,
`professionals`, `scheduling`, `users`) está organizado como un hexágono independiente.
La regla de dependencias apunta siempre hacia adentro: la infraestructura conoce a la
aplicación, la aplicación conoce al dominio, y el dominio no conoce a nadie.

![Arquitectura hexagonal](hexagonal.svg)

> El diagrama se genera desde [`hexagonal.puml`](hexagonal.puml) con PlantUML.

## Capas de cada módulo

```
<modulo>/
├── domain/
│   ├── model/        Entidades y objetos valor con sus reglas (Java puro)
│   └── service/      Servicios de dominio (p. ej. SlotGrid en scheduling)
├── application/
│   ├── port/in/      Puertos de entrada: interfaces de casos de uso, comandos y vistas
│   ├── port/out/     Puertos de salida: lo que la aplicación necesita del exterior
│   └── service/      Implementación de los casos de uso
└── infrastructure/
    └── adapter/
        ├── in/web/           Adaptadores de entrada: controladores REST y DTO
        └── out/persistence/  Adaptadores de salida: entidades JPA, repositorios Spring Data
            out/identity/     (users) cliente de la Admin API de Keycloak
```

`common/` contiene lo transversal: excepciones de dominio (`common/domain/exception`),
el manejador global de errores (`common/infrastructure/web`), la seguridad con Keycloak
(`common/infrastructure/security`) y el reloj del sistema (`common/infrastructure/config`).

## Puertos por módulo

| Módulo | Puertos de entrada (casos de uso) | Puertos de salida | Adaptadores |
|---|---|---|---|
| appointments | `ScheduleAppointmentUseCase`, `CancelAppointmentUseCase`, `AppointmentQueryUseCase`, `AppointmentReportUseCase` | `AppointmentRepositoryPort` | `AppointmentController`, `AppointmentReportController`, `AppointmentPersistenceAdapter` |
| patients | `PatientManagementUseCase`, `PatientQueryUseCase`, `PatientAccountLinkUseCase` | `PatientRepositoryPort` | `PatientController`, `PatientPersistenceAdapter` |
| professionals | `ProfessionalManagementUseCase`, `ProfessionalQueryUseCase`, `SpecialtyUseCase` | `ProfessionalRepositoryPort`, `SpecialtyRepositoryPort` | `ProfessionalController`, `SpecialtyController`, adaptadores JPA |
| scheduling | `ValidateBookingUseCase`, `AvailableSlotsUseCase`, `WeeklyAvailabilityUseCase`, `BookingSettingsUseCase` | `WeeklyAvailabilityRepositoryPort`, `SystemSettingsRepositoryPort` | `AvailableSlotController`, `WeeklyAvailabilityController`, `SystemSettingsController`, adaptadores JPA |
| users | `RegisterPatientAccountUseCase`, `SchedulerAccountUseCase`, `AccountProvisioningUseCase`, `UserQueryUseCase` | `UserRepositoryPort`, `IdentityProviderPort` | `AuthController`, `UserAdminController`, `UserPersistenceAdapter`, `KeycloakIdentityProviderAdapter` |

Los módulos se comunican **solo a través de sus puertos de entrada** (por ejemplo, citas usa
`ValidateBookingUseCase` de agendamiento y `PatientQueryUseCase` de pacientes); nunca usan
repositorios ni entidades JPA de otro módulo.

## Decisiones y principios aplicados

- **Dominio rico.** Las reglas que dependen solo del propio objeto viven en el dominio:
  `Appointment.cancel(...)` (motivo obligatorio y mínimo dos días de anticipación),
  `Appointment.schedule(...)` (no fechas pasadas), `Professional.changeAppointmentInterval(...)`
  (5–480 minutos y profesional activo), `BookingWindow` (1–52 semanas), `Patient`
  (cédula numérica, una sola cuenta por ficha).
- **Inversión de dependencias (D de SOLID).** Los casos de uso dependen de interfaces
  (`*RepositoryPort`, `IdentityProviderPort`), y Spring inyecta los adaptadores. Cambiar
  PostgreSQL o Keycloak solo afecta a un adaptador.
- **Segregación de interfaces (I de SOLID).** Los controladores dependen de puertos pequeños
  (`CancelAppointmentUseCase`, `AppointmentQueryUseCase`) y no de un servicio gigante.
  Comandos (`ScheduleAppointmentUseCase`) y consultas (`AppointmentQueryUseCase`) están separados.
- **Excepciones de dominio** (`BusinessRuleException`, `NotFoundException`, `ConflictException`,
  `ForbiddenOperationException`, `ExternalServiceException`) independientes de HTTP; el
  adaptador web (`GlobalExceptionHandler`) las traduce a 400/404/409/403/503.
- **Reloj inyectado** (`java.time.Clock`, zona `America/Bogota`): "hoy" es el día de Colombia
  aunque el servidor esté en UTC, y las pruebas fijan la fecha.
- **Compensación con el proveedor de identidad.** Si al registrar un paciente, agendador o
  profesional falla la base de datos, `AccountProvisioningService` elimina la cuenta creada en
  Keycloak para no dejar cuentas huérfanas.

## Patrones de diseño

| Patrón | Dónde | Para qué |
|---|---|---|
| Puertos y adaptadores (hexagonal) | Todos los módulos | Aislar el negocio de Spring, JPA, HTTP y Keycloak |
| Repository | `*RepositoryPort` + `*PersistenceAdapter` | Acceso a datos tras una interfaz del dominio |
| Adapter | `KeycloakIdentityProviderAdapter`, `*PersistenceAdapter` | Traducir entre el modelo del dominio y la tecnología externa |
| Command | `AppointmentCommand`, `SavePatientCommand`, `RegisterProfessionalCommand`, ... | Encapsular los datos de entrada de cada caso de uso |
| DTO / Mapper | `infrastructure/adapter/in/web/dto`, métodos `from(...)`, `toDomain/toEntity` | Separar el contrato REST y las tablas del modelo de dominio |
| Value Object | `BookingWindow`, `TimeSlot` | Conceptos inmutables con su propia validación |
| Domain Service | `SlotGrid` | Regla compartida por el cálculo de franjas libres y la validación de reservas |
| Factory method | `Appointment.schedule`, `Patient.create`, `User.newAccount`, ... | Crear objetos siempre en un estado válido |
| Facade | `AppointmentQueryUseCase` | Una sola entrada para las consultas de citas enriquecidas |

## Cómo se verifica

`backend/src/test/java/.../architecture/HexagonalArchitectureTest.java` revisa en cada
`mvn test` que:

1. el dominio no importa Spring, Jakarta ni capas externas;
2. la aplicación no importa infraestructura, JPA, web, HTTP ni seguridad;
3. cada módulo tiene `domain/model`, `port/in`, `port/out` y adaptadores web y de persistencia.
