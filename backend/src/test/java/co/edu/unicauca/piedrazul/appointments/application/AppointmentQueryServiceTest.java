package co.edu.unicauca.piedrazul.appointments.application;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentListItem;
import co.edu.unicauca.piedrazul.appointments.application.port.in.PatientAppointmentHistory;
import co.edu.unicauca.piedrazul.appointments.application.port.out.AppointmentRepositoryPort;
import co.edu.unicauca.piedrazul.appointments.application.service.AppointmentQueryService;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.model.AppointmentStatus;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientQueryUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AppointmentQueryServiceTest {

    private static final LocalDate DATE = LocalDate.of(2026, 10, 12);

    @Mock
    private AppointmentRepositoryPort repository;

    @Mock
    private PatientQueryUseCase patientQuery;

    @Mock
    private ProfessionalQueryUseCase professionalQuery;

    private AppointmentQueryService service;

    private final PatientView ana = new PatientView(10L, 5L, "1061000", "3001234567", null, "Ana Perez", "ana@mail.com");

    @BeforeEach
    void setUp() {
        service = new AppointmentQueryService(repository, patientQuery, professionalQuery);
        when(patientQuery.findByIds(anyCollection())).thenReturn(Map.of(10L, ana));
        when(professionalQuery.findByIds(anyCollection())).thenReturn(Map.of(
                20L, new ProfessionalView(20L, 6L, "Dra. Laura Gomez", 2L, "Pediatria", 30, true)));
    }

    private static Appointment appointment(Long id, LocalDate date, int hour, AppointmentStatus status) {
        return new Appointment(id, 10L, 20L, date, LocalTime.of(hour, 0), LocalTime.of(hour, 30), status,
                status == AppointmentStatus.CANCELLED ? "Viaje" : null, null);
    }

    @Test
    void list_ByProfessionalAndDate_ReturnsEnrichedRowsOrderedByHour() {
        when(repository.findByProfessionalIdAndDate(20L, DATE)).thenReturn(List.of(
                appointment(2L, DATE, 11, AppointmentStatus.SCHEDULED),
                appointment(1L, DATE, 9, AppointmentStatus.SCHEDULED)));

        List<AppointmentListItem> rows = service.list(20L, DATE, false);

        assertEquals(2, rows.size());
        assertEquals(1L, rows.getFirst().id());
        assertEquals("Ana Perez", rows.getFirst().patientName());
        assertEquals("1061000", rows.getFirst().documentNumber());
        assertEquals("3001234567", rows.getFirst().patientPhone());
        assertEquals("Dra. Laura Gomez", rows.getFirst().professionalName());
        assertEquals("Pediatria", rows.getFirst().specialtyName());
    }

    @Test
    void list_OmitsCancelledUnlessRequested() {
        when(repository.findByDate(DATE)).thenReturn(List.of(
                appointment(1L, DATE, 9, AppointmentStatus.SCHEDULED),
                appointment(2L, DATE, 10, AppointmentStatus.CANCELLED)));

        assertEquals(1, service.list(null, DATE, false).size());

        List<AppointmentListItem> all = service.list(null, DATE, true);
        assertEquals(2, all.size());
        assertEquals("CANCELLED", all.get(1).status());
        assertEquals("Viaje", all.get(1).cancellationReason());
    }

    @Test
    void list_WithoutFilters_UsesFindAll() {
        when(repository.findAll()).thenReturn(List.of());

        assertTrue(service.list(null, null, false).isEmpty());
        verify(repository).findAll();
    }

    @Test
    void list_MissingPatientAndProfessional_DoesNotFail() {
        when(repository.findByProfessionalId(20L)).thenReturn(List.of(appointment(1L, DATE, 9, AppointmentStatus.SCHEDULED)));
        when(patientQuery.findByIds(anyCollection())).thenReturn(Map.of());
        when(professionalQuery.findByIds(anyCollection())).thenReturn(Map.of());

        AppointmentListItem row = service.list(20L, null, false).getFirst();

        assertNull(row.patientName());
        assertEquals("Profesional #20", row.professionalName());
    }

    @Test
    void search_RequiresAFilter() {
        assertThrows(BusinessRuleException.class, () -> service.search(null, null));
    }

    @Test
    void search_ExcludesCancelledAndSortsByDateAndHour() {
        when(repository.findByProfessionalId(20L)).thenReturn(List.of(
                appointment(3L, DATE.plusDays(1), 8, AppointmentStatus.SCHEDULED),
                appointment(2L, DATE, 10, AppointmentStatus.CANCELLED),
                appointment(1L, DATE, 9, AppointmentStatus.SCHEDULED)));

        List<Appointment> found = service.search(20L, null);

        assertEquals(List.of(1L, 3L), found.stream().map(Appointment::getId).toList());
    }

    @Test
    void findMine_OnlyReturnsOwnAppointmentsWithFilters() {
        when(patientQuery.findByUsername("ana")).thenReturn(ana);
        when(repository.findByPatientId(10L)).thenReturn(List.of(
                appointment(1L, DATE, 9, AppointmentStatus.SCHEDULED),
                appointment(2L, DATE.plusDays(1), 9, AppointmentStatus.SCHEDULED)));

        assertEquals(2, service.findMine("ana", null, null).size());
        assertEquals(1, service.findMine("ana", 20L, DATE).size());
        assertTrue(service.findMine("ana", 99L, null).isEmpty());
    }

    @Test
    void history_ReturnsMostRecentFirst() {
        when(patientQuery.findOptionalByDocumentNumber("1061000")).thenReturn(Optional.of(ana));
        when(repository.findByPatientId(10L)).thenReturn(List.of(
                appointment(1L, DATE, 9, AppointmentStatus.SCHEDULED),
                appointment(2L, DATE.plusDays(3), 9, AppointmentStatus.CANCELLED)));

        PatientAppointmentHistory history = service.historyByDocument(" 1061000 ");

        assertEquals("Ana Perez", history.patient().fullName());
        assertEquals(List.of(2L, 1L), history.appointments().stream().map(item -> item.id()).toList());
        assertEquals("CANCELLED", history.appointments().getFirst().status());
        assertEquals("Pediatria", history.appointments().getFirst().specialtyName());
    }

    @Test
    void history_PatientWithoutAppointments_ReturnsEmptyList() {
        when(patientQuery.findOptionalByDocumentNumber("1061000")).thenReturn(Optional.of(ana));
        when(repository.findByPatientId(10L)).thenReturn(List.of());

        assertTrue(service.historyByDocument("1061000").appointments().isEmpty());
    }

    @Test
    void history_UnknownDocument_IsNotFound() {
        when(patientQuery.findOptionalByDocumentNumber("999")).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class, () -> service.historyByDocument("999"));
        assertEquals("No se encontró ningún paciente registrado con la cédula ingresada", ex.getMessage());
    }

    @Test
    void history_InvalidDocument_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> service.historyByDocument("10A"));
        assertThrows(BusinessRuleException.class, () -> service.historyByDocument(" "));
        verifyNoInteractions(patientQuery);
    }

    @Test
    void findActiveByProfessionalAndDate_ExcludesCancelled() {
        when(repository.findByProfessionalIdAndDate(20L, DATE)).thenReturn(List.of(
                appointment(1L, DATE, 9, AppointmentStatus.SCHEDULED),
                appointment(2L, DATE, 10, AppointmentStatus.CANCELLED)));

        assertEquals(1, service.findActiveByProfessionalAndDate(20L, DATE).size());
    }
}
