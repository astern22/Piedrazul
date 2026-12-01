package co.edu.unicauca.piedrazul.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.http.MediaType;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de integracion del ciclo de vida de una cita a traves de la API real:
 * HTTP -> seguridad -> casos de uso -> adaptadores JPA -> PostgreSQL.
 * Usa los datos semilla de init.sql: medico1 (lunes 08-12 y 14-18, citas de 30 min) y
 * paciente1 (cedula 1234567890). Los pasos van en orden porque comparten la cita creada.
 */
@EnabledIf("co.edu.unicauca.piedrazul.integration.PostgresIntegrationTest#dockerAvailable")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AppointmentLifecycleIntegrationTest extends PostgresIntegrationTest {

    private static final String PATIENT_DOCUMENT = "1234567890";

    /** Lunes de la proxima semana: dentro de la ventana de 4 semanas y a mas de 2 dias. */
    private static final LocalDate MONDAY = LocalDate.now(ZoneId.of("America/Bogota"))
            .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
            .plusWeeks(1);

    private static Long professionalId;
    private static Long patientId;
    private static Long appointmentId;

    private String body(Long patient, String start, String end) {
        return """
                {"patientId": %d, "professionalId": %d, "appointmentDate": "%s",
                 "startTime": "%s", "endTime": "%s"}
                """.formatted(patient, professionalId, MONDAY, start, end);
    }

    private String slotsUrl(LocalDate date) {
        return "/api/availability/professional/" + professionalId + "/slots?date=" + date;
    }

    @Test
    @Order(1)
    void seedData_IsAvailableThroughTheApi() throws Exception {
        String professionals = mockMvc.perform(get("/api/professionals/active").with(as("admin", "ADMIN")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        professionalId = ((Number) JsonPath.read(professionals, "$[0].id")).longValue();

        String patient = mockMvc.perform(get("/api/patients/document/" + PATIENT_DOCUMENT)
                        .with(as("agendador1", "SCHEDULER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Juan Perez"))
                .andReturn().getResponse().getContentAsString();
        patientId = ((Number) JsonPath.read(patient, "$.id")).longValue();
    }

    @Test
    @Order(2)
    void rf2_PatientSeesFreeSlotsOfTheProfessional() throws Exception {
        mockMvc.perform(get(slotsUrl(MONDAY)).with(as("paciente1", "PATIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(16))
                .andExpect(jsonPath("$[*].startTime", hasItem("09:00:00")));
    }

    @Test
    @Order(3)
    void rf2_PatientBooksForHimselfEvenIfBodySaysOtherwise() throws Exception {
        String created = mockMvc.perform(post("/api/appointments/create").with(as("paciente1", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(999L, "09:00:00", "09:30:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.patientId").value(patientId))
                .andReturn().getResponse().getContentAsString();
        appointmentId = ((Number) JsonPath.read(created, "$.id")).longValue();

        mockMvc.perform(get(slotsUrl(MONDAY)).with(as("paciente1", "PATIENT")))
                .andExpect(jsonPath("$.length()").value(15))
                .andExpect(jsonPath("$[*].startTime", not(hasItem("09:00:00"))));
    }

    @Test
    @Order(4)
    void rf2_TakenSlotIsRejectedWithConflict() throws Exception {
        mockMvc.perform(post("/api/appointments/create").with(as("agendador1", "SCHEDULER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(patientId, "09:00:00", "09:30:00")))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(5)
    void rf2_SlotOutsideTheProfessionalGridIsRejected() throws Exception {
        mockMvc.perform(post("/api/appointments/create").with(as("agendador1", "SCHEDULER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(patientId, "09:15:00", "09:45:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "El horario seleccionado no corresponde a una franja disponible del profesional."));
    }

    @Test
    @Order(6)
    void rf1_rf4_SchedulerListsTheDayOfTheProfessionalWithPatientData() throws Exception {
        mockMvc.perform(get("/api/appointments/list").with(as("agendador1", "SCHEDULER"))
                        .param("professionalId", professionalId.toString())
                        .param("date", MONDAY.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(appointmentId))
                .andExpect(jsonPath("$[0].patientName").value("Juan Perez"))
                .andExpect(jsonPath("$[0].documentNumber").value(PATIENT_DOCUMENT))
                .andExpect(jsonPath("$[0].startTime").value("09:00:00"));
    }

    @Test
    @Order(7)
    void rf5_ProfessionalConsultsHistoryByDocument() throws Exception {
        mockMvc.perform(get("/api/appointments/patient/document/" + PATIENT_DOCUMENT + "/history")
                        .with(as("medico1", "PROFESSIONAL")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patient.documentNumber").value(PATIENT_DOCUMENT))
                .andExpect(jsonPath("$.appointments[*].id", hasItem(appointmentId.intValue())));
    }

    @Test
    @Order(8)
    void rf7_ReportCountsTheAppointmentForItsMonth() throws Exception {
        String report = mockMvc.perform(get("/api/reports/appointments/monthly")
                        .with(as("medico1", "PROFESSIONAL"))
                        .param("year", String.valueOf(MONDAY.getYear())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyTotals.length()").value(12))
                .andReturn().getResponse().getContentAsString();

        List<Integer> monthly = JsonPath.read(report,
                "$.professionals[?(@.professionalId == " + professionalId + ")].monthlyCounts[" + (MONDAY.getMonthValue() - 1) + "]");
        assertEquals(1, monthly.size());
        assertTrue(monthly.getFirst() >= 1);
    }

    @Test
    @Order(9)
    void security_RolesAreEnforced() throws Exception {
        // Un paciente no ve el listado del personal ni el historial de otros
        mockMvc.perform(get("/api/appointments/list").with(as("paciente1", "PATIENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/appointments/patient/document/" + PATIENT_DOCUMENT + "/history")
                        .with(as("paciente1", "PATIENT")))
                .andExpect(status().isForbidden());
        // Solo medicos y administradores ven reportes
        mockMvc.perform(get("/api/reports/appointments/monthly").with(as("agendador1", "SCHEDULER")))
                .andExpect(status().isForbidden());
        // Sin token no hay acceso
        mockMvc.perform(get("/api/appointments/list"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(10)
    void rf6_PatientCancelsWithReasonAndTheSlotIsFreed() throws Exception {
        mockMvc.perform(delete("/api/appointments/me/cancel/" + appointmentId).with(as("paciente1", "PATIENT")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El motivo de la cancelación es obligatorio."));

        mockMvc.perform(delete("/api/appointments/me/cancel/" + appointmentId).with(as("paciente1", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"Viaje de trabajo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason").value("Viaje de trabajo"));

        mockMvc.perform(get(slotsUrl(MONDAY)).with(as("paciente1", "PATIENT")))
                .andExpect(jsonPath("$.length()").value(16));

        mockMvc.perform(get("/api/appointments/list").with(as("agendador1", "SCHEDULER"))
                        .param("professionalId", professionalId.toString())
                        .param("date", MONDAY.toString()))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @Order(11)
    void rf3_AdminConfiguresBookingWindowAndWeeklyAvailability() throws Exception {
        mockMvc.perform(put("/api/settings/booking-window").with(as("paciente1", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"bookingWindowWeeks\": 6}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/settings/booking-window").with(as("admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"bookingWindowWeeks\": 6}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingWindowWeeks").value(6));

        // Martes 08:00-10:00 con citas de 30 minutos -> 4 franjas nuevas
        LocalDate tuesday = MONDAY.plusDays(1);
        mockMvc.perform(get(slotsUrl(tuesday)).with(as("paciente1", "PATIENT")))
                .andExpect(jsonPath("$.length()").value(0));

        String created = mockMvc.perform(post("/api/availability").with(as("admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"professionalId": %d, "dayOfWeek": 2, "startTime": "08:00:00", "endTime": "10:00:00"}
                                """.formatted(professionalId)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long availabilityId = ((Number) JsonPath.read(created, "$.id")).longValue();

        mockMvc.perform(get(slotsUrl(tuesday)).with(as("paciente1", "PATIENT")))
                .andExpect(jsonPath("$.length()").value(4));

        // Deja los datos como estaban
        mockMvc.perform(patch("/api/availability/" + availabilityId + "/deactivate").with(as("admin", "ADMIN")))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/settings/booking-window").with(as("admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"bookingWindowWeeks\": 4}"))
                .andExpect(status().isOk());
    }

    @Test
    @Order(12)
    void schedulerCancelsWithReasonAndTheAppointmentStaysInTheHistory() throws Exception {
        String created = mockMvc.perform(post("/api/appointments/create").with(as("agendador1", "SCHEDULER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(patientId, "10:00:00", "10:30:00")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(created, "$.id")).longValue();

        mockMvc.perform(put("/api/appointments/" + id + "/cancel").with(as("paciente1", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"x\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/appointments/" + id + "/cancel").with(as("agendador1", "SCHEDULER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"El medico no puede atender\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/appointments/patient/document/" + PATIENT_DOCUMENT + "/history")
                        .with(as("medico1", "PROFESSIONAL")))
                .andExpect(jsonPath("$.appointments[?(@.id == " + id + ")].status", hasItem("CANCELLED")));
    }
}
