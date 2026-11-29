package co.edu.unicauca.piedrazul.appointments.presentation;

import co.edu.unicauca.piedrazul.appointments.application.AppointmentReportService;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.MonthlyAppointmentsReportResponse;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.ProfessionalMonthlyAppointments;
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
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AppointmentReportControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AppointmentReportService service;

    @InjectMocks
    private AppointmentReportController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private MonthlyAppointmentsReportResponse report(int year) {
        List<Integer> counts = List.of(3, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        return new MonthlyAppointmentsReportResponse(
                year,
                4,
                counts,
                List.of(new ProfessionalMonthlyAppointments(20L, "Dr. Carlos Perez", "Medico", counts, 4)));
    }

    @Test
    void testMonthly_ForChosenYear() throws Exception {
        when(service.getMonthlyReport(2025)).thenReturn(report(2025));

        mockMvc.perform(get("/api/reports/appointments/monthly").param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2025))
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.monthlyTotals.length()").value(12))
                .andExpect(jsonPath("$.professionals[0].professionalName").value("Dr. Carlos Perez"))
                .andExpect(jsonPath("$.professionals[0].specialtyName").value("Medico"))
                .andExpect(jsonPath("$.professionals[0].monthlyCounts[0]").value(3))
                .andExpect(jsonPath("$.professionals[0].monthlyCounts[2]").value(1))
                .andExpect(jsonPath("$.professionals[0].total").value(4));
    }

    @Test
    void testMonthly_WithoutYear_UsesCurrentYear() throws Exception {
        int currentYear = LocalDate.now().getYear();
        when(service.getMonthlyReport(currentYear)).thenReturn(report(currentYear));

        mockMvc.perform(get("/api/reports/appointments/monthly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(currentYear));

        verify(service).getMonthlyReport(currentYear);
    }

    @Test
    void testMonthly_InvalidYear_ReturnsBadRequest() throws Exception {
        when(service.getMonthlyReport(1900))
                .thenThrow(new IllegalArgumentException("El anio del reporte debe estar entre 2000 y 2100."));

        mockMvc.perform(get("/api/reports/appointments/monthly").param("year", "1900"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testMonthly_NonNumericYear_ReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/reports/appointments/monthly").param("year", "abc"))
                .andExpect(status().isBadRequest());
    }
}
