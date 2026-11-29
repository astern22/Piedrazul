package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalEntity;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalRepository;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityEntity;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * E3-HU02: el agendamiento solo se acepta en franjas reales de la disponibilidad
 * del profesional, de un profesional activo y dentro de la ventana de agendamiento.
 */
@ExtendWith(MockitoExtension.class)
class BookingRulesServiceTest {

    @Mock
    private ProfessionalRepository professionalRepository;

    @Mock
    private WeeklyAvailabilityRepository availabilityRepository;

    @Mock
    private SystemSettingsService settingsService;

    @InjectMocks
    private BookingRulesService service;

    private ProfessionalEntity professional;

    private LocalDate nextMonday() {
        return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    private WeeklyAvailabilityEntity mondayMorning() {
        WeeklyAvailabilityEntity availability = new WeeklyAvailabilityEntity();
        availability.setProfessionalId(10L);
        availability.setDayOfWeek(1);
        availability.setStartTime(LocalTime.of(8, 0));
        availability.setEndTime(LocalTime.of(12, 0));
        availability.setActive(true);
        return availability;
    }

    @BeforeEach
    void setUp() {
        professional = new ProfessionalEntity();
        professional.setId(10L);
        professional.setActive(true);
        professional.setAppointmentIntervalMinutes(30);
    }

    @Test
    void testValidSlot_IsAccepted() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(settingsService.getBookingWindowWeeks()).thenReturn(4);
        when(availabilityRepository.findByProfessionalIdAndDayOfWeekAndActiveTrue(10L, 1))
                .thenReturn(List.of(mondayMorning()));

        assertDoesNotThrow(() -> service.validateBookable(
                10L, nextMonday(), LocalTime.of(9, 0), LocalTime.of(9, 30)));
    }

    @Test
    void testProfessionalNotFound_IsRejected() {
        when(professionalRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.validateBookable(99L, nextMonday(), LocalTime.of(9, 0), LocalTime.of(9, 30)));

        assertEquals("El profesional seleccionado no existe.", ex.getMessage());
    }

    @Test
    void testInactiveProfessional_IsRejected() {
        professional.setActive(false);
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.validateBookable(10L, nextMonday(), LocalTime.of(9, 0), LocalTime.of(9, 30)));

        assertEquals("El profesional seleccionado no se encuentra activo.", ex.getMessage());
    }

    @Test
    void testDateBeyondBookingWindow_IsRejected() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(settingsService.getBookingWindowWeeks()).thenReturn(4);

        LocalDate beyond = LocalDate.now().plusWeeks(4).plusDays(1);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.validateBookable(10L, beyond, LocalTime.of(9, 0), LocalTime.of(9, 30)));

        assertTrue(ex.getMessage().contains("4 semanas"));
    }

    @Test
    void testTimeOutsideAvailability_IsRejected() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(settingsService.getBookingWindowWeeks()).thenReturn(4);
        when(availabilityRepository.findByProfessionalIdAndDayOfWeekAndActiveTrue(10L, 1))
                .thenReturn(List.of(mondayMorning()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.validateBookable(10L, nextMonday(), LocalTime.of(15, 0), LocalTime.of(15, 30)));

        assertEquals(
                "El horario seleccionado no corresponde a una franja disponible del profesional.",
                ex.getMessage());
    }

    @Test
    void testTimeNotAlignedWithInterval_IsRejected() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(settingsService.getBookingWindowWeeks()).thenReturn(4);
        when(availabilityRepository.findByProfessionalIdAndDayOfWeekAndActiveTrue(10L, 1))
                .thenReturn(List.of(mondayMorning()));

        assertThrows(IllegalArgumentException.class, () ->
                service.validateBookable(10L, nextMonday(), LocalTime.of(9, 10), LocalTime.of(9, 40)));
    }

    @Test
    void testWrongDuration_IsRejected() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(settingsService.getBookingWindowWeeks()).thenReturn(4);
        when(availabilityRepository.findByProfessionalIdAndDayOfWeekAndActiveTrue(10L, 1))
                .thenReturn(List.of(mondayMorning()));

        // Inicio valido pero dura 60 min y el profesional atiende de 30 en 30
        assertThrows(IllegalArgumentException.class, () ->
                service.validateBookable(10L, nextMonday(), LocalTime.of(9, 0), LocalTime.of(10, 0)));
    }

    @Test
    void testDayWithoutAvailability_IsRejected() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(settingsService.getBookingWindowWeeks()).thenReturn(4);
        when(availabilityRepository.findByProfessionalIdAndDayOfWeekAndActiveTrue(10L, 2))
                .thenReturn(List.of());

        LocalDate tuesday = nextMonday().plusDays(1);

        assertThrows(IllegalArgumentException.class, () ->
                service.validateBookable(10L, tuesday, LocalTime.of(9, 0), LocalTime.of(9, 30)));
    }

    @Test
    void testTodayWithHourAlreadyPassed_IsRejected() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(settingsService.getBookingWindowWeeks()).thenReturn(4);

        // 00:00 ya paso en cualquier momento del dia (salvo exactamente medianoche)
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.validateBookable(10L, LocalDate.now(), LocalTime.of(0, 0), LocalTime.of(0, 30)));

        assertEquals("No se puede agendar una cita en una hora que ya paso.", ex.getMessage());
    }
}
