package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingSettingsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.out.WeeklyAvailabilityRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.application.service.BookingRulesService;
import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/** Reglas para agendar. Hoy es lunes 5 de octubre de 2026, 10:00 en Bogota. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingRulesServiceTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 5);
    private static final Clock CLOCK = Clock.fixed(
            ZonedDateTime.of(TODAY, LocalTime.of(10, 0), BOGOTA).toInstant(), BOGOTA);
    private static final LocalDate NEXT_MONDAY = TODAY.plusWeeks(1);

    @Mock
    private ProfessionalQueryUseCase professionalQuery;

    @Mock
    private WeeklyAvailabilityRepositoryPort availabilityRepository;

    @Mock
    private BookingSettingsUseCase bookingSettings;

    private BookingRulesService service;

    @BeforeEach
    void setUp() {
        service = new BookingRulesService(professionalQuery, availabilityRepository, bookingSettings, CLOCK);
        when(professionalQuery.findOptionalById(10L)).thenReturn(Optional.of(professional(true)));
        when(bookingSettings.currentWindow()).thenReturn(BookingWindow.of(4));
        // Lunes de 08:00 a 12:00, citas de 30 minutos
        when(availabilityRepository.findActiveByProfessionalAndDay(10L, 1)).thenReturn(List.of(
                new WeeklyAvailability(1L, 10L, 1, LocalTime.of(8, 0), LocalTime.of(12, 0), true)));
        when(availabilityRepository.findActiveByProfessionalAndDay(anyLong(), anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(1, Integer.class) == 1
                        ? List.of(new WeeklyAvailability(1L, 10L, 1, LocalTime.of(8, 0), LocalTime.of(12, 0), true))
                        : List.of());
    }

    private static ProfessionalView professional(boolean active) {
        return new ProfessionalView(10L, 5L, "Dra. Laura", 2L, "Pediatria", 30, active);
    }

    private void validate(LocalDate date, int startHour, int startMinute, int endHour, int endMinute) {
        service.validateBookable(10L, date,
                LocalTime.of(startHour, startMinute), LocalTime.of(endHour, endMinute));
    }

    @Test
    void validSlot_IsAccepted() {
        assertDoesNotThrow(() -> validate(NEXT_MONDAY, 9, 0, 9, 30));
    }

    @Test
    void unknownProfessional_IsRejected() {
        when(professionalQuery.findOptionalById(10L)).thenReturn(Optional.empty());

        assertThrows(BusinessRuleException.class, () -> validate(NEXT_MONDAY, 9, 0, 9, 30));
    }

    @Test
    void inactiveProfessional_IsRejected() {
        when(professionalQuery.findOptionalById(10L)).thenReturn(Optional.of(professional(false)));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> validate(NEXT_MONDAY, 9, 0, 9, 30));
        assertEquals("El profesional seleccionado no se encuentra activo.", ex.getMessage());
    }

    @Test
    void dateBeyondBookingWindow_IsRejected() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> validate(TODAY.plusWeeks(5), 9, 0, 9, 30));
        assertEquals("Solo se pueden agendar citas con hasta 4 semanas de anticipacion.", ex.getMessage());
    }

    @Test
    void pastDate_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> validate(TODAY.minusWeeks(1), 9, 0, 9, 30));
    }

    @Test
    void todayWithHourAlreadyPassed_IsRejected() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> validate(TODAY, 9, 0, 9, 30));
        assertEquals("No se puede agendar una cita en una hora que ya paso.", ex.getMessage());
    }

    @Test
    void todayLaterHour_IsAccepted() {
        assertDoesNotThrow(() -> validate(TODAY, 11, 0, 11, 30));
    }

    @Test
    void timeOutsideAvailability_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> validate(NEXT_MONDAY, 13, 0, 13, 30));
    }

    @Test
    void timeNotAlignedWithInterval_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> validate(NEXT_MONDAY, 9, 15, 9, 45));
    }

    @Test
    void wrongDuration_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> validate(NEXT_MONDAY, 9, 0, 10, 0));
    }

    @Test
    void dayWithoutAvailability_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> validate(NEXT_MONDAY.plusDays(1), 9, 0, 9, 30));
    }
}
