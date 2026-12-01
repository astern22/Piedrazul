package co.edu.unicauca.piedrazul.appointments.infrastructure.web;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentReportUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.MonthlyAppointmentsReport;
import co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web.AppointmentReportController;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.infrastructure.web.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AppointmentReportControllerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-15T15:00:00Z"), ZoneId.of("America/Bogota"));

    @Mock
    private AppointmentReportUseCase appointmentReport;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AppointmentReportController(appointmentReport, CLOCK))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static MonthlyAppointmentsReport empty(int year) {
        return new MonthlyAppointmentsReport(year, 0, Collections.nCopies(12, 0), List.of());
    }

    @Test
    void monthly_ForChosenYear() throws Exception {
        when(appointmentReport.getMonthlyReport(2025)).thenReturn(empty(2025));

        mockMvc.perform(get("/api/reports/appointments/monthly").param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2025))
                .andExpect(jsonPath("$.monthlyTotals.length()").value(12));
    }

    @Test
    void monthly_WithoutYear_UsesCurrentYear() throws Exception {
        when(appointmentReport.getMonthlyReport(2026)).thenReturn(empty(2026));

        mockMvc.perform(get("/api/reports/appointments/monthly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2026));
    }

    @Test
    void monthly_InvalidYear_ReturnsBadRequest() throws Exception {
        when(appointmentReport.getMonthlyReport(anyInt()))
                .thenThrow(new BusinessRuleException("El anio del reporte debe estar entre 2000 y 2100."));

        mockMvc.perform(get("/api/reports/appointments/monthly").param("year", "1990"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void monthly_NonNumericYear_ReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/reports/appointments/monthly").param("year", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(appointmentReport);
    }
}
