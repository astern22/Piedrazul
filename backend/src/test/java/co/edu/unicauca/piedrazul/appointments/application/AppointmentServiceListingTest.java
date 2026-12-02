package co.edu.unicauca.piedrazul.appointments.application;

import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentEntity;
import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentRepository;
import co.edu.unicauca.piedrazul.appointments.presentation.command.CreateAppointmentCommand;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.AppointmentListItemResponse;
import co.edu.unicauca.piedrazul.patients.application.port.in.FindPatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientDetails;
import co.edu.unicauca.piedrazul.professionals.application.ProfessionalService;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalEntity;
import co.edu.unicauca.piedrazul.scheduling.application.BookingRulesService;
import org.junit.jupiter.api.BeforeEach;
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
 * E4-HU01 (listar citas por medico y fecha) y E3-HU02 (validacion de reglas al agendar).
 */
@ExtendWith(MockitoExtension.class)
class AppointmentServiceListingTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    @Mock
    private AppointmentRepository repository;

    @Mock
    private FindPatientUseCase patientService;

    @Mock
    private ProfessionalService professionalService;

    @Mock
    private BookingRulesService bookingRules;

    @InjectMocks
    private AppointmentService service;

    private AppointmentEntity at9;
    private AppointmentEntity at8;
    private AppointmentEntity cancelledAt10;

    private AppointmentEntity appointment(long id, long patientId, LocalTime start, String status) {
        AppointmentEntity entity = new AppointmentEntity();
        entity.setId(id);
        entity.setPatientId(patientId);
        entity.setProfessionalId(20L);
        entity.setAppointmentDate(DAY);
        entity.setStartTime(start);
        entity.setEndTime(start.plusMinutes(30));
        entity.setStatus(status);
        return entity;
    }

    @BeforeEach
    void setUp() {
        at9 = appointment(1L, 10L, LocalTime.of(9, 0), "SCHEDULED");
        at8 = appointment(2L, 11L, LocalTime.of(8, 0), "SCHEDULED");
        cancelledAt10 = appointment(3L, 10L, LocalTime.of(10, 0), "CANCELLED");
        cancelledAt10.setCancellationReason("No podre asistir");
    }

    private void stubPatientsAndProfessional() {
        when(patientService.findById(10L)).thenReturn(
                new PatientDetails(10L, 1L, "1111111111", "3001111111", null, "Ana Gomez", "ana@mail.com"));
        when(patientService.findById(11L)).thenReturn(
                new PatientDetails(11L, 2L, "2222222222", "3002222222", null, "Beto Ruiz", "beto@mail.com"));

        ProfessionalEntity professional = new ProfessionalEntity();
        professional.setId(20L);
        professional.setUserId(50L);
        professional.setSpecialtyId(3L);
        when(professionalService.findById(20L)).thenReturn(professional);
        when(professionalService.findFullNamesByUserIds(Set.of(50L))).thenReturn(Map.of(50L, "Dr. Roberto Casas"));
        when(professionalService.findSpecialtyNamesByIds(Set.of(3L))).thenReturn(Map.of(3L, "Medicina General"));
    }

    // ───────────── Listado ─────────────

    @Test
    void testList_ByProfessionalAndDate_ReturnsEnrichedRowsOrderedByHour() {
        when(repository.findByProfessionalIdAndAppointmentDate(20L, DAY))
                .thenReturn(List.of(at9, at8, cancelledAt10));
        stubPatientsAndProfessional();

        List<AppointmentListItemResponse> result = service.listAppointments(20L, DAY, false);

        // La cancelada no cuenta y las demas salen ordenadas por hora
        assertEquals(2, result.size());
        AppointmentListItemResponse first = result.get(0);
        assertEquals(2L, first.id());
        assertEquals(LocalTime.of(8, 0), first.startTime());
        assertEquals("Beto Ruiz", first.patientName());
        assertEquals("2222222222", first.documentNumber());
        assertEquals("3002222222", first.patientPhone());
        assertEquals("Dr. Roberto Casas", first.professionalName());
        assertEquals("Medicina General", first.specialtyName());
        assertEquals(1L, result.get(1).id());
        assertEquals("Ana Gomez", result.get(1).patientName());
    }

    @Test
    void testList_IncludeCancelled_ReturnsAllWithReason() {
        when(repository.findByProfessionalIdAndAppointmentDate(20L, DAY))
                .thenReturn(List.of(at9, at8, cancelledAt10));
        stubPatientsAndProfessional();

        List<AppointmentListItemResponse> result = service.listAppointments(20L, DAY, true);

        assertEquals(3, result.size());
        AppointmentListItemResponse cancelled = result.get(2);
        assertEquals("CANCELLED", cancelled.status());
        assertEquals("No podre asistir", cancelled.cancellationReason());
    }

    @Test
    void testList_NoResults_ReturnsEmptyList() {
        when(repository.findByProfessionalIdAndAppointmentDate(20L, DAY)).thenReturn(List.of());

        assertTrue(service.listAppointments(20L, DAY, false).isEmpty());
        verifyNoInteractions(patientService);
    }

    @Test
    void testList_WithoutFilters_ReturnsEveryAppointment() {
        when(repository.findAll()).thenReturn(List.of(at8));
        stubPatientsAndProfessionalFor(at8);

        assertEquals(1, service.listAppointments(null, null, false).size());
        verify(repository).findAll();
    }

    private void stubPatientsAndProfessionalFor(AppointmentEntity appointment) {
        when(patientService.findById(appointment.getPatientId())).thenReturn(
                new PatientDetails(appointment.getPatientId(), 2L, "2222222222", "3002222222", null,
                        "Beto Ruiz", "beto@mail.com"));
        ProfessionalEntity professional = new ProfessionalEntity();
        professional.setId(20L);
        professional.setUserId(50L);
        professional.setSpecialtyId(3L);
        when(professionalService.findById(20L)).thenReturn(professional);
        when(professionalService.findFullNamesByUserIds(Set.of(50L))).thenReturn(Map.of(50L, "Dr. Roberto Casas"));
        when(professionalService.findSpecialtyNamesByIds(Set.of(3L))).thenReturn(Map.of(3L, "Medicina General"));
    }

    @Test
    void testList_ByProfessionalOnly_UsesProfessionalQuery() {
        when(repository.findByProfessionalId(20L)).thenReturn(List.of(at8));
        stubPatientsAndProfessionalFor(at8);

        assertEquals(1, service.listAppointments(20L, null, false).size());
        verify(repository).findByProfessionalId(20L);
    }

    @Test
    void testList_ByDateOnly_UsesDateQuery() {
        when(repository.findByAppointmentDate(DAY)).thenReturn(List.of(at8));
        stubPatientsAndProfessionalFor(at8);

        assertEquals(1, service.listAppointments(null, DAY, false).size());
        verify(repository).findByAppointmentDate(DAY);
    }

    @Test
    void testList_MissingPatient_DoesNotFailAndLeavesNameEmpty() {
        when(repository.findByProfessionalIdAndAppointmentDate(20L, DAY)).thenReturn(List.of(at8));
        when(patientService.findById(11L)).thenThrow(new RuntimeException("Paciente no encontrado"));

        ProfessionalEntity professional = new ProfessionalEntity();
        professional.setId(20L);
        professional.setUserId(50L);
        professional.setSpecialtyId(3L);
        when(professionalService.findById(20L)).thenReturn(professional);
        when(professionalService.findFullNamesByUserIds(Set.of(50L))).thenReturn(Map.of(50L, "Dr. Roberto Casas"));
        when(professionalService.findSpecialtyNamesByIds(Set.of(3L))).thenReturn(Map.of(3L, "Medicina General"));

        List<AppointmentListItemResponse> result = service.listAppointments(20L, DAY, false);

        assertEquals(1, result.size());
        assertNull(result.get(0).patientName());
        assertNull(result.get(0).documentNumber());
        assertEquals(11L, result.get(0).patientId());
    }

    // ───────────── Reglas de agendamiento ─────────────

    @Test
    void testCreate_ValidatesBookingRulesBeforeSaving() {
        LocalDate future = LocalDate.now().plusDays(10);
        CreateAppointmentCommand command = new CreateAppointmentCommand(
                10L, 20L, future, LocalTime.of(9, 0), LocalTime.of(9, 30));
        when(repository.save(any(AppointmentEntity.class))).thenAnswer(i -> i.getArgument(0));

        service.createAppointment(command);

        verify(bookingRules).validateBookable(20L, future, LocalTime.of(9, 0), LocalTime.of(9, 30));
        verify(repository).save(any(AppointmentEntity.class));
    }

    @Test
    void testCreate_BookingRuleViolation_DoesNotSave() {
        LocalDate future = LocalDate.now().plusDays(10);
        CreateAppointmentCommand command = new CreateAppointmentCommand(
                10L, 20L, future, LocalTime.of(3, 0), LocalTime.of(3, 30));
        doThrow(new IllegalArgumentException(
                "El horario seleccionado no corresponde a una franja disponible del profesional."))
                .when(bookingRules).validateBookable(any(), any(), any(), any());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.createAppointment(command));

        assertEquals(
                "El horario seleccionado no corresponde a una franja disponible del profesional.",
                ex.getMessage());
        verify(repository, never()).save(any());
    }
}
