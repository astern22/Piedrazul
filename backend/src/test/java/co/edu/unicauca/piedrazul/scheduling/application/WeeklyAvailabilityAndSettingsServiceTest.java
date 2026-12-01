package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingWindowStatus;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.CreateAvailabilityCommand;
import co.edu.unicauca.piedrazul.scheduling.application.port.out.SystemSettingsRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.application.port.out.WeeklyAvailabilityRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.application.service.BookingSettingsService;
import co.edu.unicauca.piedrazul.scheduling.application.service.WeeklyAvailabilityService;
import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;
import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;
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

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WeeklyAvailabilityAndSettingsServiceTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 5);
    private static final Clock CLOCK = Clock.fixed(
            ZonedDateTime.of(TODAY, LocalTime.of(10, 0), BOGOTA).toInstant(), BOGOTA);

    @Mock
    private WeeklyAvailabilityRepositoryPort availabilityRepository;

    @Mock
    private ProfessionalQueryUseCase professionalQuery;

    @Mock
    private SystemSettingsRepositoryPort settingsRepository;

    private WeeklyAvailabilityService availabilityService;
    private BookingSettingsService settingsService;

    @BeforeEach
    void setUp() {
        availabilityService = new WeeklyAvailabilityService(availabilityRepository, professionalQuery);
        settingsService = new BookingSettingsService(settingsRepository, CLOCK);
        when(professionalQuery.findOptionalById(10L)).thenReturn(Optional.of(
                new ProfessionalView(10L, 5L, "Dra. Laura", 2L, "Pediatria", 30, true)));
        when(availabilityRepository.findActiveByProfessionalAndDay(10L, 1)).thenReturn(List.of(
                new WeeklyAvailability(1L, 10L, 1, LocalTime.of(8, 0), LocalTime.of(12, 0), true)));
        when(availabilityRepository.save(any(WeeklyAvailability.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private CreateAvailabilityCommand command(int startHour, int endHour) {
        return new CreateAvailabilityCommand(10L, 1, LocalTime.of(startHour, 0), LocalTime.of(endHour, 0));
    }

    @Test
    void create_ContiguousRange_IsAllowed() {
        WeeklyAvailability created = availabilityService.create(command(12, 14));

        assertTrue(created.isActive());
        verify(availabilityRepository).save(any(WeeklyAvailability.class));
    }

    @Test
    void create_OverlappingRange_IsRejected() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> availabilityService.create(command(11, 13)));
        assertTrue(ex.getMessage().startsWith("El horario se cruza con otro ya registrado"));
        verify(availabilityRepository, never()).save(any());
    }

    @Test
    void create_InvalidRange_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> availabilityService.create(command(14, 12)));
    }

    @Test
    void create_UnknownProfessional_IsNotFound() {
        when(professionalQuery.findOptionalById(10L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> availabilityService.create(command(14, 16)));
    }

    @Test
    void create_InactiveProfessional_IsRejected() {
        when(professionalQuery.findOptionalById(10L)).thenReturn(Optional.of(
                new ProfessionalView(10L, 5L, "Dra. Laura", 2L, "Pediatria", 30, false)));

        assertThrows(BusinessRuleException.class, () -> availabilityService.create(command(14, 16)));
    }

    @Test
    void deactivate_MarksAsInactive() {
        when(availabilityRepository.findById(1L)).thenReturn(Optional.of(
                new WeeklyAvailability(1L, 10L, 1, LocalTime.of(8, 0), LocalTime.of(12, 0), true)));

        availabilityService.deactivate(1L);

        ArgumentCaptor<WeeklyAvailability> captor = ArgumentCaptor.forClass(WeeklyAvailability.class);
        verify(availabilityRepository).save(captor.capture());
        assertFalse(captor.getValue().isActive());
    }

    @Test
    void deactivate_NotFound() {
        when(availabilityRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> availabilityService.deactivate(9L));
    }

    @Test
    void bookingWindow_DefaultsToFourWeeks() {
        when(settingsRepository.findBookingWindow()).thenReturn(Optional.empty());

        BookingWindowStatus status = settingsService.getBookingWindow();

        assertEquals(4, status.bookingWindowWeeks());
        assertEquals(TODAY.plusWeeks(4), status.lastBookableDate());
    }

    @Test
    void bookingWindow_UpdateIsValidated() {
        when(settingsRepository.saveBookingWindow(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(6, settingsService.updateBookingWindow(6).bookingWindowWeeks());
        assertThrows(BusinessRuleException.class, () -> settingsService.updateBookingWindow(0));
        verify(settingsRepository, times(1)).saveBookingWindow(BookingWindow.of(6));
    }
}
