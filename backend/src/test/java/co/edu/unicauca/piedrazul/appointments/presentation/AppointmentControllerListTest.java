package co.edu.unicauca.piedrazul.appointments.presentation;

import co.edu.unicauca.piedrazul.appointments.application.AppointmentService;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.AppointmentListItemResponse;
import co.edu.unicauca.piedrazul.common.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * E4-HU01 / E4-HU02: endpoint de listado que alimenta la tabla y la exportacion a CSV.
 */
@ExtendWith(MockitoExtension.class)
class AppointmentControllerListTest {

    private MockMvc mockMvc;

    @Mock
    private AppointmentService appointmentService;

    @InjectMocks
    private AppointmentController appointmentController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(appointmentController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private AppointmentListItemResponse item() {
        return new AppointmentListItemResponse(
                1L, 10L, "Ana Gomez", "1111111111", "3001111111",
                20L, "Dr. Roberto Casas", "Medicina General",
                LocalDate.of(2026, 12, 1), LocalTime.of(8, 0), LocalTime.of(8, 30),
                "SCHEDULED", null);
    }

    @Test
    void testList_ByProfessionalAndDate() throws Exception {
        when(appointmentService.listAppointments(eq(20L), eq(LocalDate.of(2026, 12, 1)), eq(false)))
                .thenReturn(List.of(item()));

        mockMvc.perform(get("/api/appointments/list")
                        .param("professionalId", "20")
                        .param("date", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].patientName").value("Ana Gomez"))
                .andExpect(jsonPath("$[0].documentNumber").value("1111111111"))
                .andExpect(jsonPath("$[0].professionalName").value("Dr. Roberto Casas"))
                .andExpect(jsonPath("$[0].specialtyName").value("Medicina General"))
                .andExpect(jsonPath("$[0].appointmentDate").value("2026-12-01"))
                .andExpect(jsonPath("$[0].status").value("SCHEDULED"));
    }

    @Test
    void testList_WithoutFilters_UsesDefaults() throws Exception {
        when(appointmentService.listAppointments(isNull(), isNull(), eq(false)))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/appointments/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(appointmentService).listAppointments(isNull(), isNull(), eq(false));
    }

    @Test
    void testList_IncludeCancelledFlagIsForwarded() throws Exception {
        when(appointmentService.listAppointments(eq(20L), eq(LocalDate.of(2026, 12, 1)), eq(true)))
                .thenReturn(List.of(item()));

        mockMvc.perform(get("/api/appointments/list")
                        .param("professionalId", "20")
                        .param("date", "2026-12-01")
                        .param("includeCancelled", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }
}
