package co.edu.unicauca.piedrazul.appointments.application;

import co.edu.unicauca.piedrazul.appointments.application.port.in.MonthlyAppointmentsReport;
import co.edu.unicauca.piedrazul.appointments.application.port.out.AppointmentRepositoryPort;
import co.edu.unicauca.piedrazul.appointments.application.service.AppointmentReportService;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.model.AppointmentStatus;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AppointmentReportServiceTest {

    @Mock
    private AppointmentRepositoryPort repository;

    @Mock
    private ProfessionalQueryUseCase professionalQuery;

    private AppointmentReportService service;

    @BeforeEach
    void setUp() {
        service = new AppointmentReportService(repository, professionalQuery);
        when(professionalQuery.findByIds(anyCollection())).thenReturn(Map.of(
                20L, new ProfessionalView(20L, 6L, "Dra. Laura Gomez", 2L, "Pediatria", 30, true),
                21L, new ProfessionalView(21L, 7L, "Andres Ruiz", 3L, "Fisioterapia", 30, true)));
    }

    private static Appointment appointment(Long professionalId, int month, AppointmentStatus status) {
        return new Appointment(null, 10L, professionalId, LocalDate.of(2026, month, 10),
                LocalTime.of(9, 0), LocalTime.of(9, 30), status, null, null);
    }

    @Test
    void countsByMonthAndProfessional() {
        when(repository.findByDateBetween(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31))).thenReturn(List.of(
                appointment(20L, 1, AppointmentStatus.SCHEDULED),
                appointment(20L, 1, AppointmentStatus.SCHEDULED),
                appointment(20L, 3, AppointmentStatus.SCHEDULED),
                appointment(21L, 3, AppointmentStatus.SCHEDULED)));

        MonthlyAppointmentsReport report = service.getMonthlyReport(2026);

        assertEquals(2026, report.year());
        assertEquals(4, report.total());
        assertEquals(2, report.monthlyTotals().get(0));
        assertEquals(2, report.monthlyTotals().get(2));
        assertEquals(12, report.monthlyTotals().size());
        // Ordenado por nombre: Andres Ruiz primero
        assertEquals("Andres Ruiz", report.professionals().getFirst().professionalName());
        assertEquals(3, report.professionals().get(1).total());
        assertEquals("Pediatria", report.professionals().get(1).specialtyName());
    }

    @Test
    void ignoresCancelledAppointments() {
        when(repository.findByDateBetween(any(), any())).thenReturn(List.of(
                appointment(20L, 5, AppointmentStatus.SCHEDULED),
                appointment(20L, 5, AppointmentStatus.CANCELLED)));

        assertEquals(1, service.getMonthlyReport(2026).total());
    }

    @Test
    void yearWithoutAppointments_ReturnsEmptyReport() {
        when(repository.findByDateBetween(any(), any())).thenReturn(List.of());

        MonthlyAppointmentsReport report = service.getMonthlyReport(2025);

        assertEquals(0, report.total());
        assertTrue(report.professionals().isEmpty());
        verifyNoInteractions(professionalQuery);
    }

    @Test
    void unknownProfessional_ShowsIdInsteadOfFailing() {
        when(repository.findByDateBetween(any(), any())).thenReturn(List.of(appointment(99L, 2, AppointmentStatus.SCHEDULED)));

        assertEquals("Profesional #99", service.getMonthlyReport(2026).professionals().getFirst().professionalName());
    }

    @Test
    void invalidYear_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> service.getMonthlyReport(1999));
        assertThrows(BusinessRuleException.class, () -> service.getMonthlyReport(2101));
        assertThrows(BusinessRuleException.class, () -> service.getMonthlyReport(null));
    }
}
