package co.edu.unicauca.piedrazul.scheduling.domain;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;
import co.edu.unicauca.piedrazul.scheduling.domain.model.TimeSlot;
import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;
import co.edu.unicauca.piedrazul.scheduling.domain.service.SlotGrid;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SchedulingDomainTest {

    private static WeeklyAvailability range(int startHour, int endHour) {
        return new WeeklyAvailability(null, 10L, 1,
                LocalTime.of(startHour, 0), LocalTime.of(endHour, 0), true);
    }

    @Test
    void slotGrid_SplitsRangeByInterval() {
        List<TimeSlot> slots = SlotGrid.buildSlots(List.of(range(8, 10)), 30);

        assertEquals(4, slots.size());
        assertEquals(new TimeSlot(LocalTime.of(8, 0), LocalTime.of(8, 30)), slots.getFirst());
        assertEquals(new TimeSlot(LocalTime.of(9, 30), LocalTime.of(10, 0)), slots.getLast());
    }

    @Test
    void slotGrid_DiscardsIncompleteLastSlot() {
        List<TimeSlot> slots = SlotGrid.buildSlots(List.of(range(8, 9)), 40);

        assertEquals(1, slots.size());
    }

    @Test
    void slotGrid_MergesOverlappingRangesWithoutDuplicates() {
        List<TimeSlot> slots = SlotGrid.buildSlots(List.of(range(8, 10), range(9, 11)), 60);

        assertEquals(3, slots.size());
        assertEquals(LocalTime.of(10, 0), slots.getLast().startTime());
    }

    @Test
    void slotGrid_WithoutInterval_ReturnsNoSlots() {
        assertTrue(SlotGrid.buildSlots(List.of(range(8, 10)), 0).isEmpty());
    }

    @Test
    void weeklyAvailability_StartMustBeBeforeEnd() {
        assertThrows(BusinessRuleException.class, () -> WeeklyAvailability.create(
                10L, 1, LocalTime.of(10, 0), LocalTime.of(10, 0)));
        assertThrows(BusinessRuleException.class, () -> WeeklyAvailability.create(
                10L, 1, LocalTime.of(11, 0), LocalTime.of(10, 0)));
    }

    @Test
    void weeklyAvailability_DayMustBeBetweenOneAndSeven() {
        assertThrows(BusinessRuleException.class, () -> WeeklyAvailability.create(
                10L, 8, LocalTime.of(8, 0), LocalTime.of(10, 0)));
    }

    @Test
    void weeklyAvailability_ContiguousRangesDoNotOverlap() {
        WeeklyAvailability morning = range(8, 12);

        assertFalse(morning.overlaps(LocalTime.of(12, 0), LocalTime.of(14, 0)));
        assertTrue(morning.overlaps(LocalTime.of(11, 0), LocalTime.of(13, 0)));
    }

    @Test
    void bookingWindow_ValidatesLimits() {
        assertThrows(BusinessRuleException.class, () -> BookingWindow.of(0));
        assertThrows(BusinessRuleException.class, () -> BookingWindow.of(53));
        assertThrows(BusinessRuleException.class, () -> BookingWindow.of(null));
        assertEquals(1, BookingWindow.of(1).weeks());
        assertEquals(52, BookingWindow.of(52).weeks());
        assertEquals(4, BookingWindow.defaultWindow().weeks());
    }

    @Test
    void bookingWindow_ContainsFromTodayToLastDayIncluded() {
        LocalDate today = LocalDate.of(2026, 10, 5);
        BookingWindow window = BookingWindow.of(2);

        assertTrue(window.contains(today, today));
        assertTrue(window.contains(today.plusWeeks(2), today));
        assertFalse(window.contains(today.plusWeeks(2).plusDays(1), today));
        assertFalse(window.contains(today.minusDays(1), today));
        assertEquals("1 semana", BookingWindow.of(1).describe());
    }
}
