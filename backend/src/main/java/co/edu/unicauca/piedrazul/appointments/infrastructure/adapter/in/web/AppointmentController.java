package co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentCommand;
import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentListItem;
import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentQueryUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.CancelAppointmentUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.PatientAppointmentHistory;
import co.edu.unicauca.piedrazul.appointments.application.port.in.ScheduleAppointmentUseCase;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web.dto.AppointmentRequest;
import co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web.dto.AppointmentResponse;
import co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web.dto.CancelAppointmentRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Adaptador de entrada REST para las citas medicas. Los permisos por rol estan en SecurityConfig. */
@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final ScheduleAppointmentUseCase scheduleAppointment;
    private final CancelAppointmentUseCase cancelAppointment;
    private final AppointmentQueryUseCase appointmentQuery;

    public AppointmentController(ScheduleAppointmentUseCase scheduleAppointment,
                                 CancelAppointmentUseCase cancelAppointment,
                                 AppointmentQueryUseCase appointmentQuery) {
        this.scheduleAppointment = scheduleAppointment;
        this.cancelAppointment = cancelAppointment;
        this.appointmentQuery = appointmentQuery;
    }

    @PostMapping("/create")
    public ResponseEntity<AppointmentResponse> createAppointment(@Valid @RequestBody AppointmentRequest request,
                                                                 Authentication authentication) {
        // Un paciente solo puede agendar para si mismo: se ignora el patientId del cuerpo
        Long patientId = isPatient(authentication)
                ? appointmentQuery.patientIdOf(authentication.getName())
                : request.patientId();

        return ResponseEntity.ok(AppointmentResponse.from(
                scheduleAppointment.schedule(toCommand(patientId, request))));
    }

    /** Reprograma una cita (personal). Aplica las mismas reglas que al agendar. */
    @PutMapping("/{id}")
    public ResponseEntity<AppointmentResponse> updateAppointment(@PathVariable Long id,
                                                                 @Valid @RequestBody AppointmentRequest request) {
        return ResponseEntity.ok(AppointmentResponse.from(
                scheduleAppointment.reschedule(id, toCommand(request.patientId(), request))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppointmentResponse> getAppointmentById(@PathVariable Long id) {
        return appointmentQuery.findById(id)
                .map(appointment -> ResponseEntity.ok(AppointmentResponse.from(appointment)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/professional/{professionalId}")
    public ResponseEntity<List<AppointmentResponse>> getAppointmentsByProfessionalId(
            @PathVariable Long professionalId) {
        return ResponseEntity.ok(toResponses(appointmentQuery.findByProfessional(professionalId)));
    }

    @GetMapping
    public ResponseEntity<List<AppointmentResponse>> getAllAppointments() {
        return ResponseEntity.ok(toResponses(appointmentQuery.findAll()));
    }

    /** Citas del paciente autenticado (solo rol PATIENT, ver SecurityConfig). */
    @GetMapping("/me")
    public ResponseEntity<List<AppointmentResponse>> getMyAppointments(
            Authentication authentication,
            @RequestParam(required = false) Long professionalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(toResponses(
                appointmentQuery.findMine(authentication.getName(), professionalId, date)));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<AppointmentResponse>> getAppointmentsByPatientId(@PathVariable Long patientId) {
        return ResponseEntity.ok(toResponses(appointmentQuery.findByPatient(patientId)));
    }

    /** Historial de citas de un paciente a partir de su cedula (RF5). */
    @GetMapping("/patient/document/{documentNumber}/history")
    public ResponseEntity<PatientAppointmentHistory> getAppointmentHistoryByDocument(
            @PathVariable String documentNumber) {
        return ResponseEntity.ok(appointmentQuery.historyByDocument(documentNumber));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAppointment(@PathVariable Long id) {
        scheduleAppointment.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<List<AppointmentResponse>> search(
            @RequestParam(required = false) Long professionalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(toResponses(appointmentQuery.search(professionalId, date)));
    }

    /**
     * Listado para el personal (agendador, medico, administrador): citas con nombre y documento
     * del paciente, ordenadas por hora. Alimenta la tabla y la exportacion a CSV (RF1 y RF4).
     */
    @GetMapping("/list")
    public ResponseEntity<List<AppointmentListItem>> list(
            @RequestParam(required = false) Long professionalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "false") boolean includeCancelled) {
        return ResponseEntity.ok(appointmentQuery.list(professionalId, date, includeCancelled));
    }

    /** El paciente cancela una cita propia con su justificacion (RF6). */
    @RequestMapping(value = "/me/cancel/{id}",
            method = {RequestMethod.DELETE, RequestMethod.POST, RequestMethod.PUT})
    public ResponseEntity<AppointmentResponse> cancelAppointmentById(
            @PathVariable Long id,
            @RequestBody(required = false) CancelAppointmentRequest body,
            @RequestParam(value = "reason", required = false) String reasonParam,
            @RequestParam(value = "motivo", required = false) String motivoParam,
            Authentication authentication) {

        String reason = firstNonBlank(body != null ? body.reason() : null, reasonParam, motivoParam);

        return ResponseEntity.ok(AppointmentResponse.from(
                cancelAppointment.cancelOwnAppointment(id, authentication.getName(), reason)));
    }

    /**
     * El agendador o el administrador cancela una cita con justificacion (ver SecurityConfig:
     * PUT /api/appointments/** es solo ADMIN y SCHEDULER). La cita no se borra: queda en el
     * historial del paciente y fuera de los reportes.
     */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<AppointmentResponse> cancelAsStaff(@PathVariable Long id,
                                                             @RequestBody(required = false) CancelAppointmentRequest body) {
        String reason = firstNonBlank(body != null ? body.reason() : null);
        return ResponseEntity.ok(AppointmentResponse.from(cancelAppointment.cancelAsStaff(id, reason)));
    }

    private static AppointmentCommand toCommand(Long patientId, AppointmentRequest request) {
        return new AppointmentCommand(
                patientId,
                request.professionalId(),
                request.appointmentDate(),
                request.startTime(),
                request.endTime());
    }

    private static List<AppointmentResponse> toResponses(List<Appointment> appointments) {
        return appointments.stream().map(AppointmentResponse::from).toList();
    }

    private static boolean isPatient(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_PATIENT".equals(a.getAuthority()));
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
