package co.edu.unicauca.piedrazul.appointments.infrastructure.web;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentCommand;
import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentListItem;
import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentQueryUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.CancelAppointmentUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.PatientAppointmentHistory;
import co.edu.unicauca.piedrazul.appointments.application.port.in.ScheduleAppointmentUseCase;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.model.AppointmentStatus;
import co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web.AppointmentController;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.ConflictException;
import co.edu.unicauca.piedrazul.common.domain.exception.ForbiddenOperationException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.common.infrastructure.web.GlobalExceptionHandler;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AppointmentControllerTest {

    private static final String BODY = """
            {"patientId": 99, "professionalId": 20, "appointmentDate": "2026-10-12",
             "startTime": "09:00:00", "endTime": "09:30:00"}
            """;

    @Mock
    private ScheduleAppointmentUseCase scheduleAppointment;

    @Mock
    private CancelAppointmentUseCase cancelAppointment;

    @Mock
    private AppointmentQueryUseCase appointmentQuery;

    private MockMvc mockMvc;

    private final UsernamePasswordAuthenticationToken patientAuth = new UsernamePasswordAuthenticationToken(
            "ana", null, List.of(new SimpleGrantedAuthority("ROLE_PATIENT")));
    private final UsernamePasswordAuthenticationToken schedulerAuth = new UsernamePasswordAuthenticationToken(
            "agenda", null, List.of(new SimpleGrantedAuthority("ROLE_SCHEDULER")));

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AppointmentController(scheduleAppointment, cancelAppointment, appointmentQuery))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static Appointment appointment(Long patientId, AppointmentStatus status) {
        return new Appointment(1L, patientId, 20L, LocalDate.of(2026, 10, 12),
                LocalTime.of(9, 0), LocalTime.of(9, 30), status,
                status == AppointmentStatus.CANCELLED ? "Viaje" : null, null);
    }

    @Test
    void create_AsPatient_IgnoresPatientIdFromBody() throws Exception {
        when(appointmentQuery.patientIdOf("ana")).thenReturn(10L);
        when(scheduleAppointment.schedule(any(AppointmentCommand.class)))
                .thenReturn(appointment(10L, AppointmentStatus.SCHEDULED));

        mockMvc.perform(post("/api/appointments/create").principal(patientAuth)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value(10))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.appointmentDate").value("2026-10-12"));

        verify(scheduleAppointment).schedule(argThat(cmd -> cmd.patientId().equals(10L)));
    }

    @Test
    void create_AsScheduler_UsesPatientIdFromBody() throws Exception {
        when(scheduleAppointment.schedule(any(AppointmentCommand.class)))
                .thenReturn(appointment(99L, AppointmentStatus.SCHEDULED));

        mockMvc.perform(post("/api/appointments/create").principal(schedulerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());

        verify(scheduleAppointment).schedule(argThat(cmd -> cmd.patientId().equals(99L)));
        verify(appointmentQuery, never()).patientIdOf(any());
    }

    @Test
    void create_MissingProfessional_ReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/appointments/create").principal(schedulerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\": 1, \"appointmentDate\": \"2026-10-12\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(scheduleAppointment);
    }

    @Test
    void create_BusinessRuleViolation_ReturnsMessage() throws Exception {
        when(scheduleAppointment.schedule(any(AppointmentCommand.class)))
                .thenThrow(new BusinessRuleException("No se puede agendar una cita en una fecha anterior a hoy."));

        mockMvc.perform(post("/api/appointments/create").principal(schedulerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No se puede agendar una cita en una fecha anterior a hoy."));
    }

    @Test
    void create_SlotTaken_ReturnsConflict() throws Exception {
        when(scheduleAppointment.schedule(any(AppointmentCommand.class)))
                .thenThrow(new ConflictException("El horario ya no está disponible. Por favor selecciona otra franja."));

        mockMvc.perform(post("/api/appointments/create").principal(schedulerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void getById_NotFound() throws Exception {
        when(appointmentQuery.findById(9L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/appointments/9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void me_UsesAuthenticatedUser() throws Exception {
        when(appointmentQuery.findMine("ana", null, null)).thenReturn(List.of(appointment(10L, AppointmentStatus.SCHEDULED)));

        mockMvc.perform(get("/api/appointments/me").principal(patientAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patientId").value(10));
    }

    @Test
    void list_ForwardsFilters() throws Exception {
        LocalDate date = LocalDate.of(2026, 10, 12);
        when(appointmentQuery.list(20L, date, true)).thenReturn(List.of(new AppointmentListItem(
                1L, 10L, "Ana Perez", "1061000", "300", 20L, "Dra. Laura", "Pediatria",
                date, LocalTime.of(9, 0), LocalTime.of(9, 30), "SCHEDULED", null)));

        mockMvc.perform(get("/api/appointments/list")
                        .param("professionalId", "20")
                        .param("date", "2026-10-12")
                        .param("includeCancelled", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentNumber").value("1061000"));
    }

    @Test
    void history_Success() throws Exception {
        PatientView patient = new PatientView(10L, 5L, "1061000", "300", null, "Ana Perez", "ana@mail.com");
        when(appointmentQuery.historyByDocument("1061000")).thenReturn(new PatientAppointmentHistory(patient, List.of()));

        mockMvc.perform(get("/api/appointments/patient/document/1061000/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patient.fullName").value("Ana Perez"))
                .andExpect(jsonPath("$.appointments").isEmpty());
    }

    @Test
    void history_NotFound_Returns404() throws Exception {
        when(appointmentQuery.historyByDocument("999"))
                .thenThrow(new NotFoundException("No se encontró ningún paciente registrado con la cédula ingresada"));

        mockMvc.perform(get("/api/appointments/patient/document/999/history"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancel_WithBody() throws Exception {
        when(cancelAppointment.cancelOwnAppointment(1L, "ana", "Viaje"))
                .thenReturn(appointment(10L, AppointmentStatus.CANCELLED));

        mockMvc.perform(delete("/api/appointments/me/cancel/1").principal(patientAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \" Viaje \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason").value("Viaje"));
    }

    @Test
    void cancel_WithMotivoParam() throws Exception {
        when(cancelAppointment.cancelOwnAppointment(1L, "ana", "Viaje"))
                .thenReturn(appointment(10L, AppointmentStatus.CANCELLED));

        mockMvc.perform(post("/api/appointments/me/cancel/1").principal(patientAuth).param("motivo", "Viaje"))
                .andExpect(status().isOk());
    }

    @Test
    void cancel_NotOwner_ReturnsForbidden() throws Exception {
        when(cancelAppointment.cancelOwnAppointment(eq(1L), eq("ana"), any()))
                .thenThrow(new ForbiddenOperationException("No tienes permiso para cancelar esta cita."));

        mockMvc.perform(delete("/api/appointments/me/cancel/1").principal(patientAuth).param("reason", "Viaje"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No tienes permiso para cancelar esta cita."));
    }

    @Test
    void cancel_WithoutReason_ReturnsBadRequest() throws Exception {
        when(cancelAppointment.cancelOwnAppointment(1L, "ana", null))
                .thenThrow(new BusinessRuleException("El motivo de la cancelación es obligatorio."));

        mockMvc.perform(delete("/api/appointments/me/cancel/1").principal(patientAuth))
                .andExpect(status().isBadRequest());
    }

    @Test
    void delete_ReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/appointments/1"))
                .andExpect(status().isNoContent());

        verify(scheduleAppointment).delete(1L);
    }

    @Test
    void cancelAsStaff_UsesTheReasonFromTheBody() throws Exception {
        when(cancelAppointment.cancelAsStaff(1L, "El medico no puede atender"))
                .thenReturn(appointment(10L, AppointmentStatus.CANCELLED));

        mockMvc.perform(put("/api/appointments/1/cancel").principal(schedulerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"El medico no puede atender\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(scheduleAppointment, never()).delete(any());
    }
}
