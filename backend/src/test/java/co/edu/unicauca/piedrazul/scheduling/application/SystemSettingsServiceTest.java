package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.SystemSettingsEntity;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.SystemSettingsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * E3-HU01: el administrador configura la ventana de agendamiento (semanas).
 */
@ExtendWith(MockitoExtension.class)
class SystemSettingsServiceTest {

    @Mock
    private SystemSettingsRepository repository;

    @InjectMocks
    private SystemSettingsService service;

    private SystemSettingsEntity settings(int weeks) {
        SystemSettingsEntity entity = new SystemSettingsEntity();
        entity.setId(1L);
        entity.setBookingWindowWeeks(weeks);
        return entity;
    }

    @Test
    void testGetBookingWindowWeeks_WithoutSavedRow_ReturnsDefault() {
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

        assertEquals(SystemSettingsService.DEFAULT_BOOKING_WINDOW_WEEKS, service.getBookingWindowWeeks());
    }

    @Test
    void testGetBookingWindowWeeks_ReturnsStoredValue() {
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(settings(6)));

        assertEquals(6, service.getBookingWindowWeeks());
    }

    @Test
    void testUpdateBookingWindowWeeks_UpdatesExistingRow() {
        SystemSettingsEntity existing = settings(4);
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(existing));
        when(repository.save(any(SystemSettingsEntity.class))).thenAnswer(i -> i.getArgument(0));

        int result = service.updateBookingWindowWeeks(8);

        assertEquals(8, result);
        ArgumentCaptor<SystemSettingsEntity> captor = ArgumentCaptor.forClass(SystemSettingsEntity.class);
        verify(repository).save(captor.capture());
        assertSame(existing, captor.getValue());
        assertEquals(8, captor.getValue().getBookingWindowWeeks());
    }

    @Test
    void testUpdateBookingWindowWeeks_CreatesRowWhenMissing() {
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(repository.save(any(SystemSettingsEntity.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(3, service.updateBookingWindowWeeks(3));
        verify(repository).save(any(SystemSettingsEntity.class));
    }

    @Test
    void testUpdateBookingWindowWeeks_InvalidValues_AreRejected() {
        for (Integer invalid : new Integer[]{null, 0, -1, 53}) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> service.updateBookingWindowWeeks(invalid));
            assertTrue(ex.getMessage().contains("entre 1 y 52"));
        }
        verify(repository, never()).save(any());
    }

    @Test
    void testUpdateBookingWindowWeeks_LimitsAreAccepted() {
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(repository.save(any(SystemSettingsEntity.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(1, service.updateBookingWindowWeeks(1));
        assertEquals(52, service.updateBookingWindowWeeks(52));
    }

    // ---------------- CR-01: plazo de cancelacion configurable ----------------

    @Test
    void testCancellationPolicy_WithoutSavedRow_Is48Hours() {
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

        assertEquals(48, service.getCancellationPolicy().minNoticeHours());
    }

    @Test
    void testCancellationPolicy_ReadsTheStoredValueEveryTime() {
        SystemSettingsEntity stored = new SystemSettingsEntity();
        stored.setBookingWindowWeeks(4);
        stored.setCancellationNoticeHours(24);
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(stored));

        assertEquals(24, service.getCancellationPolicy().minNoticeHours());
        stored.setCancellationNoticeHours(6);
        assertEquals(6, service.getCancellationPolicy().minNoticeHours());
    }

    @Test
    void testUpdateCancellationNotice_SavesTheNewValue() {
        SystemSettingsEntity stored = new SystemSettingsEntity();
        stored.setBookingWindowWeeks(4);
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(stored));
        when(repository.save(any(SystemSettingsEntity.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(12, service.updateCancellationNoticeHours(12).minNoticeHours());
        assertEquals(12, stored.getCancellationNoticeHours());
        assertEquals(4, stored.getBookingWindowWeeks());
    }

    @Test
    void testUpdateCancellationNotice_CreatesRowWithDefaultsWhenMissing() {
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(repository.save(any(SystemSettingsEntity.class))).thenAnswer(i -> i.getArgument(0));

        service.updateCancellationNoticeHours(72);

        ArgumentCaptor<SystemSettingsEntity> captor = ArgumentCaptor.forClass(SystemSettingsEntity.class);
        verify(repository).save(captor.capture());
        assertEquals(72, captor.getValue().getCancellationNoticeHours());
        assertEquals(SystemSettingsService.DEFAULT_BOOKING_WINDOW_WEEKS, captor.getValue().getBookingWindowWeeks());
    }

    @Test
    void testUpdateCancellationNotice_InvalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.updateCancellationNoticeHours(0));
        assertThrows(IllegalArgumentException.class, () -> service.updateCancellationNoticeHours(721));
        assertThrows(IllegalArgumentException.class, () -> service.updateCancellationNoticeHours(null));
        verify(repository, never()).save(any());
    }
}
