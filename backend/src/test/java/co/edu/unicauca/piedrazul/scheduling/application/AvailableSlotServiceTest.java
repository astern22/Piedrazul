package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentQueryUseCase;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.model.AppointmentStatus;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingSettingsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.out.WeeklyAvailabilityRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.application.service.AvailableSlotService;
import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;
import co.edu.unicauca.piedrazul.scheduling.domain.model.TimeSlot;
import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/** Hoy es lunes 5 de octubre de 2026, 10:00 en Bogota. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AvailableSlotServiceTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 5);
    private static final Clock CLOCK = Clock.fixed(
            ZonedDateTime.of(TODAY, LocalTime.of(10, 0), BOGOTA).toInstant(), BOGOTA);
    private static final LocalDate NEXT_MONDAY = TODAY.plusWeeks(1);

    @Mock
    private WeeklyAvailabilityRepositoryPort availabilityRepository;

    @Mock
    private ProfessionalQueryUseCase professionalQuery;

    @Mock
    private AppointmentQueryUseCase appointmentQuery;

    @Mock
    private BookingSettingsUseCase bookingSettings;

    private AvailableSlotService service;

    @BeforeEach
    void setUp() {
        service = new AvailableSlotService(
                availabilityRepository, professionalQuery, appointmentQuery, bookingSettings, CLOCK);
        when(professionalQuery.findOptionalById(10L)).thenReturn(Optional.of(professional(true)));
        when(bookingSettings.currentWindow()).thenReturn(BookingWindow.of(4));
        // Lunes de 08:00 a 12:00, citas de 60 minutos -> 4 franjas
        when(availabilityRepository.findActiveByProfessionalAndDay(10L, 1)).thenReturn(List.of(
                new WeeklyAvailability(1L, 10L, 1, LocalTime.of(8, 0), LocalTime.of(12, 0), true)));
        when(appointmentQuery.findActiveByProfessionalAndDate(any(), any())).thenReturn(List.of());
    }

    private static ProfessionalView professional(boolean active) {
        return new ProfessionalView(10L, 5L, "Dra. Laura", 2L, "Pediatria", 60, active);
    }

    private static Appointment booked(int hour) {
        return new Appointment(1L, 7L, 10L, NEXT_MONDAY, LocalTime.of(hour, 0), LocalTime.of(hour + 1, 0),
                AppointmentStatus.SCHEDULED, null, null);
    }

    @Test
    void withoutAppointments_AllSlotsAreFree() {
        List<TimeSlot> slots = service.getAvailableSlots(10L, NEXT_MONDAY);

        assertEquals(4, slots.size());
        assertEquals(LocalTime.of(8, 0), slots.getFirst().startTime());
    }

    @Test
    void bookedSlot_IsNotOffered() {
        when(appointmentQuery.findActiveByProfessionalAndDate(10L, NEXT_MONDAY)).thenReturn(List.of(booked(9)));

        List<TimeSlot> slots = service.getAvailableSlots(10L, NEXT_MONDAY);

        assertEquals(3, slots.size());
        assertTrue(slots.stream().noneMatch(slot -> slot.startTime().equals(LocalTime.of(9, 0))));
    }

    @Test
    void dayWithoutAvailability_ReturnsEmpty() {
        when(availabilityRepository.findActiveByProfessionalAndDay(anyLong(), anyInt())).thenReturn(List.of());

        assertTrue(service.getAvailableSlots(10L, NEXT_MONDAY.plusDays(1)).isEmpty());
    }

    @Test
    void dateBeyondBookingWindow_ReturnsEmpty() {
        assertTrue(service.getAvailableSlots(10L, TODAY.plusWeeks(5)).isEmpty());
        verifyNoInteractions(appointmentQuery);
    }

    @Test
    void lastDayOfWindow_IsIncluded() {
        LocalDate lastDay = TODAY.plusWeeks(4); // tambien es lunes

        assertEquals(4, service.getAvailableSlots(10L, lastDay).size());
    }

    @Test
    void pastDate_ReturnsEmpty() {
        assertTrue(service.getAvailableSlots(10L, TODAY.minusWeeks(1)).isEmpty());
    }

    @Test
    void today_OnlyOffersSlotsThatHaveNotStarted() {
        // Son las 10:00: la franja de 10:00 ya empezo; queda solo la de 11:00
        List<TimeSlot> slots = service.getAvailableSlots(10L, TODAY);

        assertEquals(1, slots.size());
        assertEquals(LocalTime.of(11, 0), slots.getFirst().startTime());
    }

    @Test
    void unknownProfessional_IsNotFound() {
        when(professionalQuery.findOptionalById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getAvailableSlots(99L, NEXT_MONDAY));
    }

    @Test
    void inactiveProfessional_IsRejected() {
        when(professionalQuery.findOptionalById(10L)).thenReturn(Optional.of(professional(false)));

        assertThrows(BusinessRuleException.class, () -> service.getAvailableSlots(10L, NEXT_MONDAY));
    }
}
