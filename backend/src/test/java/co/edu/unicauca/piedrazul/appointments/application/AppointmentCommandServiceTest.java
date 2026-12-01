package co.edu.unicauca.piedrazul.appointments.application;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentCommand;
import co.edu.unicauca.piedrazul.appointments.application.port.out.AppointmentRepositoryPort;
import co.edu.unicauca.piedrazul.appointments.application.service.AppointmentCommandService;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.model.AppointmentStatus;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.ConflictException;
import co.edu.unicauca.piedrazul.common.domain.exception.ForbiddenOperationException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientQueryUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.ValidateBookingUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Hoy es lunes 5 de octubre de 2026, 10:00 en Bogota. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AppointmentCommandServiceTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 5);
    private static final Clock CLOCK = Clock.fixed(
            ZonedDateTime.of(TODAY, LocalTime.of(10, 0), BOGOTA).toInstant(), BOGOTA);
    private static final LocalDate DATE = TODAY.plusDays(7);

    @Mock
    private AppointmentRepositoryPort repository;

    @Mock
    private ValidateBookingUseCase bookingRules;

    @Mock
    private PatientQueryUseCase patientQuery;

    private AppointmentCommandService service;

    @BeforeEach
    void setUp() {
        service = new AppointmentCommandService(repository, bookingRules, patientQuery, CLOCK);
        when(patientQuery.findById(10L)).thenReturn(patient(10L));
        when(patientQuery.findByUsername("ana")).thenReturn(patient(10L));
        when(repository.findByProfessionalIdAndDate(20L, DATE)).thenReturn(List.of());
        when(repository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment appointment = invocation.getArgument(0);
            if (appointment.getId() == null) {
                appointment.setId(1L);
            }
            return appointment;
        });
    }

    private static PatientView patient(Long id) {
        return new PatientView(id, 5L, "1061000", "300", null, "Ana Perez", "ana@mail.com");
    }

    private static AppointmentCommand command(int hour) {
        return new AppointmentCommand(10L, 20L, DATE, LocalTime.of(hour, 0), LocalTime.of(hour + 1, 0));
    }

    private static Appointment existing(Long id, int hour, AppointmentStatus status, LocalDate date) {
        return new Appointment(id, 10L, 20L, date, LocalTime.of(hour, 0), LocalTime.of(hour + 1, 0),
                status, null, null);
    }

    @Test
    void schedule_ValidatesRulesAndSaves() {
        Appointment created = service.schedule(command(9));

        assertEquals(1L, created.getId());
        assertEquals(AppointmentStatus.SCHEDULED, created.getStatus());
        verify(bookingRules).validateBookable(20L, DATE, LocalTime.of(9, 0), LocalTime.of(10, 0));
        verify(repository).save(any(Appointment.class));
    }

    @Test
    void schedule_BookingRuleViolation_DoesNotSave() {
        doThrow(new BusinessRuleException("El horario seleccionado no corresponde a una franja disponible del profesional."))
                .when(bookingRules).validateBookable(any(), any(), any(), any());

        assertThrows(BusinessRuleException.class, () -> service.schedule(command(9)));
        verify(repository, never()).save(any());
    }

    @Test
    void schedule_PastDate_IsRejectedBeforeAnyQuery() {
        AppointmentCommand past = new AppointmentCommand(10L, 20L, TODAY.minusDays(1),
                LocalTime.of(9, 0), LocalTime.of(10, 0));

        assertThrows(BusinessRuleException.class, () -> service.schedule(past));
        verifyNoInteractions(bookingRules);
    }

    @Test
    void schedule_UnknownPatient_IsNotFound() {
        when(patientQuery.findById(10L)).thenThrow(new NotFoundException("Paciente no encontrado con ID: 10"));

        assertThrows(NotFoundException.class, () -> service.schedule(command(9)));
        verify(repository, never()).save(any());
    }

    @Test
    void schedule_OverlappingSlot_IsConflict() {
        when(repository.findByProfessionalIdAndDate(20L, DATE))
                .thenReturn(List.of(existing(7L, 9, AppointmentStatus.SCHEDULED, DATE)));

        assertThrows(ConflictException.class, () -> service.schedule(command(9)));
        verify(repository, never()).save(any());
    }

    @Test
    void schedule_AdjacentSlot_IsAllowed() {
        when(repository.findByProfessionalIdAndDate(20L, DATE))
                .thenReturn(List.of(existing(7L, 8, AppointmentStatus.SCHEDULED, DATE)));

        assertDoesNotThrow(() -> service.schedule(command(9)));
    }

    @Test
    void schedule_CancelledAppointmentDoesNotBlockTheSlot() {
        when(repository.findByProfessionalIdAndDate(20L, DATE))
                .thenReturn(List.of(existing(7L, 9, AppointmentStatus.CANCELLED, DATE)));

        assertDoesNotThrow(() -> service.schedule(command(9)));
    }

    @Test
    void reschedule_IgnoresItselfWhenCheckingOverlaps() {
        Appointment current = existing(7L, 9, AppointmentStatus.SCHEDULED, DATE);
        when(repository.findById(7L)).thenReturn(Optional.of(current));
        when(repository.findByProfessionalIdAndDate(20L, DATE)).thenReturn(List.of(current));

        Appointment updated = service.reschedule(7L, command(9));

        assertEquals(7L, updated.getId());
    }

    @Test
    void reschedule_NotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.reschedule(99L, command(9)));
    }

    @Test
    void delete_NotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.delete(99L));
        verify(repository, never()).deleteById(any());
    }

    @Test
    void cancelOwnAppointment_Success() {
        Appointment appointment = existing(7L, 9, AppointmentStatus.SCHEDULED, DATE);
        when(repository.findById(7L)).thenReturn(Optional.of(appointment));

        Appointment cancelled = service.cancelOwnAppointment(7L, "ana", "Viaje");

        assertTrue(cancelled.isCancelled());
        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(repository).save(captor.capture());
        assertEquals("Viaje", captor.getValue().getCancellationReason());
    }

    @Test
    void cancelOwnAppointment_OtherPatient_IsForbidden() {
        when(repository.findById(7L)).thenReturn(Optional.of(existing(7L, 9, AppointmentStatus.SCHEDULED, DATE)));
        when(patientQuery.findByUsername("luis")).thenReturn(patient(99L));

        assertThrows(ForbiddenOperationException.class, () -> service.cancelOwnAppointment(7L, "luis", "Viaje"));
        verify(repository, never()).save(any());
    }

    @Test
    void cancelOwnAppointment_WithoutReason_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> service.cancelOwnAppointment(7L, "ana", " "));
        verify(repository, never()).findById(any());
    }

    @Test
    void cancelOwnAppointment_TomorrowIsTooLate() {
        when(repository.findById(7L)).thenReturn(Optional.of(
                existing(7L, 9, AppointmentStatus.SCHEDULED, TODAY.plusDays(1))));

        assertThrows(BusinessRuleException.class, () -> service.cancelOwnAppointment(7L, "ana", "Viaje"));
    }

    @Test
    void cancelOwnAppointment_NotFound() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.cancelOwnAppointment(7L, "ana", "Viaje"));
    }

    @Test
    void cancelAsStaff_KeepsTheAppointmentAsCancelled() {
        when(repository.findById(7L)).thenReturn(Optional.of(
                existing(7L, 9, AppointmentStatus.SCHEDULED, TODAY.plusDays(1))));

        Appointment cancelled = service.cancelAsStaff(7L, "El medico no puede atender");

        assertTrue(cancelled.isCancelled());
        verify(repository, never()).deleteById(any());
    }

    @Test
    void cancelAsStaff_NotFound() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.cancelAsStaff(7L, "Motivo"));
    }
}
