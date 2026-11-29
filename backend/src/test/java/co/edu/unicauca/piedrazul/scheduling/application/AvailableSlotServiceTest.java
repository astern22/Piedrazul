package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.appointments.application.AppointmentService;
import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentEntity;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalEntity;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalRepository;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityEntity;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityRepository;
import co.edu.unicauca.piedrazul.scheduling.presentation.dto.AvailableSlotResponse;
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
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AvailableSlotServiceTest {

    private static final int WINDOW_WEEKS = 4;

    @Mock
    private WeeklyAvailabilityRepository availabilityRepository;

    @Mock
    private ProfessionalRepository professionalRepository;

    @Mock
    private AppointmentService appointmentService;

    @Mock
    private SystemSettingsService settingsService;

    @InjectMocks
    private AvailableSlotService service;

    private ProfessionalEntity professional;

    /** Proximo lunes (siempre futuro y dentro de la ventana de 4 semanas). */
    private LocalDate nextMonday() {
        return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    private WeeklyAvailabilityEntity availability(int dayOfWeek, LocalTime start, LocalTime end) {
        WeeklyAvailabilityEntity availability = new WeeklyAvailabilityEntity();
        availability.setProfessionalId(10L);
        availability.setDayOfWeek(dayOfWeek);
        availability.setStartTime(start);
        availability.setEndTime(end);
        availability.setActive(true);
        return availability;
    }

    @BeforeEach
    void setUp() {
        professional = new ProfessionalEntity();
        professional.setId(10L);
        professional.setActive(true);
        professional.setAppointmentIntervalMinutes(30);

        lenient().when(settingsService.getBookingWindowWeeks()).thenReturn(WINDOW_WEEKS);
    }

    @Test
    void testGetAvailableSlots_ProfessionalNotFound_ThrowsException() {
        when(professionalRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                service.getAvailableSlots(99L, nextMonday()));

        assertEquals("Profesional no encontrado", ex.getMessage());
    }

    @Test
    void testGetAvailableSlots_ProfessionalInactive_ThrowsException() {
        professional.setActive(false);
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                service.getAvailableSlots(10L, nextMonday()));

        assertEquals("El profesional no esta activo", ex.getMessage());
    }

    @Test
    void testGetAvailableSlots_NoOccupiedAppointments() {
        LocalDate monday = nextMonday();
        WeeklyAvailabilityEntity availability = availability(1, LocalTime.of(8, 0), LocalTime.of(10, 0));

        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(availabilityRepository.findByProfessionalIdAndDayOfWeek(10L, 1))
                .thenReturn(List.of(availability));
        when(appointmentService.findAppointments(10L, monday))
                .thenReturn(Collections.emptyList());

        List<AvailableSlotResponse> slots = service.getAvailableSlots(10L, monday);

        assertNotNull(slots);
        assertEquals(4, slots.size());
        assertEquals(LocalTime.of(8, 0), slots.get(0).startTime());
        assertEquals(LocalTime.of(8, 30), slots.get(0).endTime());
        assertEquals(LocalTime.of(8, 30), slots.get(1).startTime());
        assertEquals(LocalTime.of(9, 0), slots.get(1).endTime());
        assertEquals(LocalTime.of(9, 0), slots.get(2).startTime());
        assertEquals(LocalTime.of(9, 30), slots.get(2).endTime());
        assertEquals(LocalTime.of(9, 30), slots.get(3).startTime());
        assertEquals(LocalTime.of(10, 0), slots.get(3).endTime());
    }

    @Test
    void testGetAvailableSlots_WithOverlappingAppointment() {
        LocalDate monday = nextMonday();
        WeeklyAvailabilityEntity availability = availability(1, LocalTime.of(8, 0), LocalTime.of(10, 0));

        AppointmentEntity booked = new AppointmentEntity();
        booked.setId(100L);
        booked.setStartTime(LocalTime.of(8, 30));
        booked.setEndTime(LocalTime.of(9, 0));

        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(availabilityRepository.findByProfessionalIdAndDayOfWeek(10L, 1))
                .thenReturn(List.of(availability));
        when(appointmentService.findAppointments(10L, monday))
                .thenReturn(List.of(booked));

        List<AvailableSlotResponse> slots = service.getAvailableSlots(10L, monday);

        assertNotNull(slots);
        assertEquals(3, slots.size());
        assertEquals(LocalTime.of(8, 0), slots.get(0).startTime());
        assertEquals(LocalTime.of(9, 0), slots.get(1).startTime());
        assertEquals(LocalTime.of(9, 30), slots.get(2).startTime());
    }

    @Test
    void testGetAvailableSlots_NoAvailabilityForDay() {
        LocalDate tuesday = nextMonday().plusDays(1);

        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(availabilityRepository.findByProfessionalIdAndDayOfWeek(10L, 2))
                .thenReturn(Collections.emptyList());
        when(appointmentService.findAppointments(10L, tuesday))
                .thenReturn(Collections.emptyList());

        List<AvailableSlotResponse> slots = service.getAvailableSlots(10L, tuesday);

        assertNotNull(slots);
        assertTrue(slots.isEmpty());
    }

    @Test
    void testGetAvailableSlots_OverlappingRangesAreMerged_NoDuplicateSlots() {
        LocalDate monday = nextMonday();

        WeeklyAvailabilityEntity morning = availability(1, LocalTime.of(8, 0), LocalTime.of(12, 0));
        WeeklyAvailabilityEntity overlapping = availability(1, LocalTime.of(9, 0), LocalTime.of(12, 0));

        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(availabilityRepository.findByProfessionalIdAndDayOfWeek(10L, 1))
                .thenReturn(List.of(morning, overlapping));
        when(appointmentService.findAppointments(10L, monday))
                .thenReturn(Collections.emptyList());

        List<AvailableSlotResponse> slots = service.getAvailableSlots(10L, monday);

        // 08:00 a 12:00 en bloques de 30 min = 8 franjas, sin repetir las de 09:00-12:00
        assertEquals(8, slots.size());
        assertEquals(LocalTime.of(8, 0), slots.get(0).startTime());
        assertEquals(LocalTime.of(11, 30), slots.get(7).startTime());
    }

    @Test
    void testGetAvailableSlots_WhenAppointmentIsCancelled_SlotIsFreedAndAvailable() {
        LocalDate monday = nextMonday();
        WeeklyAvailabilityEntity availability = availability(1, LocalTime.of(8, 0), LocalTime.of(10, 0));

        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(availabilityRepository.findByProfessionalIdAndDayOfWeek(10L, 1))
                .thenReturn(List.of(availability));

        when(appointmentService.findAppointments(10L, monday))
                .thenReturn(Collections.emptyList());

        List<AvailableSlotResponse> slots = service.getAvailableSlots(10L, monday);

        assertNotNull(slots);
        assertEquals(4, slots.size());
        assertTrue(slots.stream().anyMatch(s -> s.startTime().equals(LocalTime.of(8, 30))
                && s.endTime().equals(LocalTime.of(9, 0))));
    }

    // ==========================================
    // E3-HU01: ventana de agendamiento (semanas)
    // ==========================================

    @Test
    void testGetAvailableSlots_DateBeyondBookingWindow_ReturnsEmpty() {
        LocalDate beyondWindow = LocalDate.now().plusWeeks(WINDOW_WEEKS).plusDays(1);
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));

        List<AvailableSlotResponse> slots = service.getAvailableSlots(10L, beyondWindow);

        assertTrue(slots.isEmpty());
        verifyNoInteractions(availabilityRepository);
    }

    @Test
    void testGetAvailableSlots_LastDayOfWindow_IsIncluded() {
        LocalDate lastDay = LocalDate.now().plusWeeks(WINDOW_WEEKS);
        int dayOfWeek = lastDay.getDayOfWeek().getValue();
        WeeklyAvailabilityEntity availability =
                availability(dayOfWeek, LocalTime.of(8, 0), LocalTime.of(9, 0));

        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(availabilityRepository.findByProfessionalIdAndDayOfWeek(10L, dayOfWeek))
                .thenReturn(List.of(availability));
        when(appointmentService.findAppointments(10L, lastDay))
                .thenReturn(Collections.emptyList());

        assertEquals(2, service.getAvailableSlots(10L, lastDay).size());
    }

    @Test
    void testGetAvailableSlots_WindowChange_IsAppliedImmediately() {
        LocalDate inThreeWeeks = LocalDate.now().plusWeeks(3);
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(settingsService.getBookingWindowWeeks()).thenReturn(2);

        assertTrue(service.getAvailableSlots(10L, inThreeWeeks).isEmpty());
        verifyNoInteractions(availabilityRepository);
    }

    @Test
    void testGetAvailableSlots_PastDate_ReturnsEmpty() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));

        List<AvailableSlotResponse> slots = service.getAvailableSlots(10L, LocalDate.now().minusDays(1));

        assertTrue(slots.isEmpty());
        verify(availabilityRepository, never()).findByProfessionalIdAndDayOfWeek(anyLong(), anyInt());
    }

    @Test
    void testGetAvailableSlots_Today_OnlyOffersSlotsThatHaveNotStarted() {
        LocalDate today = LocalDate.now();
        int dayOfWeek = today.getDayOfWeek().getValue();
        WeeklyAvailabilityEntity allDay =
                availability(dayOfWeek, LocalTime.of(0, 0), LocalTime.of(23, 30));

        when(professionalRepository.findById(10L)).thenReturn(Optional.of(professional));
        when(availabilityRepository.findByProfessionalIdAndDayOfWeek(10L, dayOfWeek))
                .thenReturn(List.of(allDay));
        when(appointmentService.findAppointments(10L, today))
                .thenReturn(Collections.emptyList());

        LocalTime before = LocalTime.now();
        List<AvailableSlotResponse> slots = service.getAvailableSlots(10L, today);

        assertTrue(slots.stream().allMatch(slot -> slot.startTime().isAfter(before)));
    }
}
