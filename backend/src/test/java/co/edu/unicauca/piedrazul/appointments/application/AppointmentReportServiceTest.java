package co.edu.unicauca.piedrazul.appointments.application;

import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentEntity;
import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentRepository;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.MonthlyAppointmentsReportResponse;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.ProfessionalMonthlyAppointments;
import co.edu.unicauca.piedrazul.professionals.application.ProfessionalService;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Requisito 7: reporte grafico de cantidad de citas por mes y medico, para un anio elegido.
 */
@ExtendWith(MockitoExtension.class)
class AppointmentReportServiceTest {

    @Mock
    private AppointmentRepository repository;

    @Mock
    private ProfessionalService professionalService;

    @InjectMocks
    private AppointmentReportService service;

    private AppointmentEntity appointment(long id, long professionalId, LocalDate date, String status) {
        AppointmentEntity entity = new AppointmentEntity();
        entity.setId(id);
        entity.setPatientId(1L);
        entity.setProfessionalId(professionalId);
        entity.setAppointmentDate(date);
        entity.setStartTime(LocalTime.of(8, 0));
        entity.setEndTime(LocalTime.of(8, 30));
        entity.setStatus(status);
        return entity;
    }

    private ProfessionalEntity professional(long id, long userId, long specialtyId) {
        ProfessionalEntity entity = new ProfessionalEntity();
        entity.setId(id);
        entity.setUserId(userId);
        entity.setSpecialtyId(specialtyId);
        return entity;
    }

    @Test
    void testMonthlyReport_CountsByMonthAndProfessional() {
        when(repository.findByAppointmentDateBetween(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(
                        appointment(1, 20, LocalDate.of(2026, 1, 5), "SCHEDULED"),
                        appointment(2, 20, LocalDate.of(2026, 1, 20), "COMPLETED"),
                        appointment(3, 20, LocalDate.of(2026, 3, 2), "SCHEDULED"),
                        appointment(4, 21, LocalDate.of(2026, 3, 9), "SCHEDULED"),
                        appointment(5, 21, LocalDate.of(2026, 12, 31), "SCHEDULED")));
        when(professionalService.findById(20L)).thenReturn(professional(20, 50, 3));
        when(professionalService.findById(21L)).thenReturn(professional(21, 51, 4));
        when(professionalService.findFullNamesByUserIds(Set.of(50L, 51L)))
                .thenReturn(Map.of(50L, "Dr. Carlos Perez", 51L, "Dra. Ana Gomez"));
        when(professionalService.findSpecialtyNamesByIds(Set.of(3L, 4L)))
                .thenReturn(Map.of(3L, "Medico", 4L, "Terapeuta"));

        MonthlyAppointmentsReportResponse report = service.getMonthlyReport(2026);

        assertEquals(2026, report.year());
        assertEquals(5, report.total());
        assertEquals(2, report.professionals().size());

        // Ordenados por nombre: "Dr. Carlos Perez" antes que "Dra. Ana Gomez"
        ProfessionalMonthlyAppointments carlos = report.professionals().get(0);
        assertEquals("Dr. Carlos Perez", carlos.professionalName());
        assertEquals("Medico", carlos.specialtyName());
        assertEquals(12, carlos.monthlyCounts().size());
        assertEquals(2, carlos.monthlyCounts().get(0));   // enero
        assertEquals(0, carlos.monthlyCounts().get(1));   // febrero
        assertEquals(1, carlos.monthlyCounts().get(2));   // marzo
        assertEquals(3, carlos.total());

        ProfessionalMonthlyAppointments ana = report.professionals().get(1);
        assertEquals("Dra. Ana Gomez", ana.professionalName());
        assertEquals(1, ana.monthlyCounts().get(2));      // marzo
        assertEquals(1, ana.monthlyCounts().get(11));     // diciembre
        assertEquals(2, ana.total());

        assertEquals(12, report.monthlyTotals().size());
        assertEquals(2, report.monthlyTotals().get(0));
        assertEquals(2, report.monthlyTotals().get(2));   // marzo: una de cada medico
        assertEquals(1, report.monthlyTotals().get(11));
    }

    @Test
    void testMonthlyReport_IgnoresCancelledAppointments() {
        when(repository.findByAppointmentDateBetween(any(), any()))
                .thenReturn(List.of(
                        appointment(1, 20, LocalDate.of(2026, 2, 3), "SCHEDULED"),
                        appointment(2, 20, LocalDate.of(2026, 2, 4), "CANCELLED"),
                        appointment(3, 20, LocalDate.of(2026, 2, 5), "cancelada")));
        when(professionalService.findById(20L)).thenReturn(professional(20, 50, 3));
        when(professionalService.findFullNamesByUserIds(Set.of(50L))).thenReturn(Map.of(50L, "Dr. Carlos Perez"));
        when(professionalService.findSpecialtyNamesByIds(Set.of(3L))).thenReturn(Map.of(3L, "Medico"));

        MonthlyAppointmentsReportResponse report = service.getMonthlyReport(2026);

        assertEquals(1, report.total());
        assertEquals(1, report.professionals().get(0).monthlyCounts().get(1));
    }

    @Test
    void testMonthlyReport_YearWithoutAppointments_ReturnsEmptyReport() {
        when(repository.findByAppointmentDateBetween(any(), any())).thenReturn(List.of());

        MonthlyAppointmentsReportResponse report = service.getMonthlyReport(2019);

        assertEquals(2019, report.year());
        assertEquals(0, report.total());
        assertTrue(report.professionals().isEmpty());
        assertEquals(12, report.monthlyTotals().size());
        assertTrue(report.monthlyTotals().stream().allMatch(count -> count == 0));
        verifyNoInteractions(professionalService);
    }

    @Test
    void testMonthlyReport_UnknownProfessional_ShowsIdInsteadOfFailing() {
        when(repository.findByAppointmentDateBetween(any(), any()))
                .thenReturn(List.of(appointment(1, 99, LocalDate.of(2026, 5, 5), "SCHEDULED")));
        when(professionalService.findById(99L)).thenThrow(new RuntimeException("Profesional no encontrado"));

        MonthlyAppointmentsReportResponse report = service.getMonthlyReport(2026);

        assertEquals("Profesional #99", report.professionals().get(0).professionalName());
        assertNull(report.professionals().get(0).specialtyName());
        assertEquals(1, report.professionals().get(0).monthlyCounts().get(4));
    }

    @Test
    void testMonthlyReport_InvalidYear_IsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.getMonthlyReport(null));
        assertThrows(IllegalArgumentException.class, () -> service.getMonthlyReport(1999));
        assertThrows(IllegalArgumentException.class, () -> service.getMonthlyReport(2101));
        verifyNoInteractions(repository);
    }

    @Test
    void testMonthlyReport_QueriesWholeYear() {
        when(repository.findByAppointmentDateBetween(any(), any())).thenReturn(List.of());

        service.getMonthlyReport(2024);

        verify(repository).findByAppointmentDateBetween(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));
    }
}
