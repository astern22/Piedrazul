package co.edu.unicauca.piedrazul.appointments.presentation;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import co.edu.unicauca.piedrazul.appointments.application.AppointmentService;
import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentEntity;
import co.edu.unicauca.piedrazul.appointments.presentation.command.CreateAppointmentCommand;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.AppointmentRequest;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.AppointmentListItemResponse;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.AppointmentResponse;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.CancelAppointmentRequest;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.PatientAppointmentHistoryResponse;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.RescheduleAppointmentRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @PostMapping("/create")
    public ResponseEntity<?> createAppointment(@Valid @RequestBody AppointmentRequest request,
            Authentication authentication) {
        try {
            // Un paciente solo puede agendar para si mismo: se ignora el patientId del
            // cuerpo
            Long patientId = isPatient(authentication)
                    ? service.getPatientIdByUsername((String) authentication.getPrincipal())
                    : request.patientId();

            CreateAppointmentCommand command = new CreateAppointmentCommand(
                    patientId, request.professionalId(), request.appointmentDate(),
                    request.startTime(), request.endTime());

            AppointmentEntity createdAppointment = service.createAppointment(command);

            AppointmentResponse response = new AppointmentResponse(
                    createdAppointment.getId(), createdAppointment.getPatientId(),
                    createdAppointment.getProfessionalId(), createdAppointment.getAppointmentDate(),
                    createdAppointment.getStartTime(), createdAppointment.getEndTime(),
                    createdAppointment.getStatus());

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<AppointmentEntity> updateAppointment(@PathVariable Long id,
            @Valid @RequestBody AppointmentEntity appointment) {
        AppointmentEntity existingAppointment = service.getAppointmentById(id);
        if (existingAppointment != null) {
            existingAppointment.setProfessionalId(appointment.getProfessionalId());
            existingAppointment.setPatientId(appointment.getPatientId());
            existingAppointment.setAppointmentDate(appointment.getAppointmentDate());
            existingAppointment.setStartTime(appointment.getStartTime());
            existingAppointment.setEndTime(appointment.getEndTime());
            existingAppointment.setStatus(appointment.getStatus());
            if (appointment.getCreatedAt() != null) {
                existingAppointment.setCreatedAt(appointment.getCreatedAt());
            }

            AppointmentEntity updatedAppointment = service.updateAppointment(existingAppointment);
            return ResponseEntity.ok(updatedAppointment);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<?> rescheduleAppointment(@PathVariable Long id,
            @Valid @RequestBody RescheduleAppointmentRequest request, Authentication authentication) {
        boolean canManageAll = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())
                        || "ROLE_SCHEDULER".equals(authority.getAuthority()));
        try {
            return ResponseEntity
                    .ok(service.rescheduleAppointment(id, request, authentication.getName(), canManageAll));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (org.springframework.web.server.ResponseStatusException e) {
            return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", e.getReason()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppointmentEntity> getAppointmentById(@PathVariable Long id) {
        AppointmentEntity appointment = service.getAppointmentById(id);
        if (appointment != null) {
            return ResponseEntity.ok(appointment);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/professional/{professionalId}")
    public ResponseEntity<List<AppointmentEntity>> getAppointmentsByProfessionalId(
            @PathVariable("professionalId") Long professionalId) {
        return ResponseEntity.ok(service.getAppointmentsByProfessionalId(professionalId));
    }

    @GetMapping
    public ResponseEntity<List<AppointmentEntity>> getAllAppointments() {
        List<AppointmentEntity> appointments = service.getAllAppointments();
        return ResponseEntity.ok(appointments);
    }

    /** Citas del paciente autenticado (solo rol PATIENT, ver SecurityConfig). */
    @GetMapping("/me")
    public ResponseEntity<List<AppointmentEntity>> getMyAppointments(
            Authentication authentication,
            @RequestParam(required = false) Long professionalId,
            @RequestParam(required = false) LocalDate date) {
        return ResponseEntity.ok(service.getAppointmentsByUsername(
                (String) authentication.getPrincipal(), professionalId, date));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<AppointmentEntity>> getAppointmentsByPatientId(@PathVariable Long patientId) {
        return ResponseEntity.ok(service.getAppointmentsByPatientId(patientId));
    }

    @GetMapping("/patient/document/{documentNumber}/history")
    public ResponseEntity<PatientAppointmentHistoryResponse> getAppointmentHistoryByDocument(
            @PathVariable String documentNumber) {
        return ResponseEntity.ok(service.getAppointmentHistoryByDocument(documentNumber));
    }

    /**
     * El agendador o el administrador cancela una cita con un motivo de la lista (CR-01).
     * La cita no se borra: queda CANCELADA y la franja se libera.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteAppointment(@PathVariable Long id,
            @RequestBody(required = false) CancelAppointmentRequest body,
            @RequestParam(value = "reason", required = false) String reasonParam,
            @RequestParam(value = "detail", required = false) String detailParam) {
        AppointmentEntity existingAppointment = service.getAppointmentById(id);
        if (existingAppointment == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            AppointmentEntity cancelled = service.cancelAppointmentAsStaff(existingAppointment,
                    firstNonBlank(body != null ? body.getReason() : null, reasonParam),
                    firstNonBlank(body != null ? body.getDetail() : null, detailParam));
            return ResponseEntity.ok(cancelled);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/search")
    public List<AppointmentEntity> search(
            @RequestParam(required = false) Long professionalId,
            @RequestParam(required = false) LocalDate date) {

        return service.findAppointments(
                professionalId,
                date);
    }

    /**
     * Listado para el personal (agendador, medico, administrador): citas con nombre
     * y documento
     * del paciente, ordenadas por hora. Se usa tanto para la tabla como para
     * exportar a CSV.
     * Los filtros son opcionales; por defecto no incluye las canceladas.
     */
    @GetMapping("/list")
    public ResponseEntity<List<AppointmentListItemResponse>> list(
            @RequestParam(required = false) Long professionalId,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(defaultValue = "false") boolean includeCancelled) {

        return ResponseEntity.ok(service.listAppointments(professionalId, date, includeCancelled));
    }

    private boolean isPatient(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_PATIENT".equals(a.getAuthority()));
    }

    @RequestMapping(value = "/me/cancel/{id}", method = { RequestMethod.DELETE, RequestMethod.POST, RequestMethod.PUT })
    public ResponseEntity<?> cancelAppointmentById(
            @PathVariable Long id,
            @RequestBody(required = false) CancelAppointmentRequest body,
            @RequestParam(value = "reason", required = false) String reasonParam,
            @RequestParam(value = "motivo", required = false) String motivoParam,
            @RequestParam(value = "detail", required = false) String detailParam,
            Authentication auth) {

        // CR-01: el motivo se elige de la lista (VIAJE, SALUD, TRABAJO u OTRO con detalle)
        String reason = firstNonBlank(body != null ? body.getReason() : null, reasonParam, motivoParam);
        String detail = firstNonBlank(body != null ? body.getDetail() : null, detailParam);

        if (reason == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Selecciona el motivo de la cancelación."));
        }

        AppointmentEntity existingAppointment = service.getAppointmentById(id);

        if (existingAppointment == null) {
            return ResponseEntity.notFound().build();
        }

        String username = auth.getName();
        Long patId = service.getPatientIdByUsername(username);

        if (patId == null ||
                !existingAppointment.getPatientId().equals(patId)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "No tienes permiso para cancelar esta cita."));
        }

        try {
            AppointmentEntity app = service.cancelAppointment(existingAppointment, reason, detail);

            return ResponseEntity.ok(app);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return null;
    }
}
