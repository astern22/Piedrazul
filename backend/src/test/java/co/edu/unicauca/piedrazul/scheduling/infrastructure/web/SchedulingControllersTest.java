package co.edu.unicauca.piedrazul.scheduling.infrastructure.web;

import co.edu.unicauca.piedrazul.common.infrastructure.web.GlobalExceptionHandler;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.AvailableSlotsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingSettingsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingWindowStatus;
import co.edu.unicauca.piedrazul.scheduling.domain.model.TimeSlot;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.AvailableSlotController;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.SystemSettingsController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SchedulingControllersTest {

    @Mock
    private AvailableSlotsUseCase availableSlots;

    @Mock
    private BookingSettingsUseCase bookingSettings;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AvailableSlotController(availableSlots), new SystemSettingsController(bookingSettings))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void availableSlots() throws Exception {
        LocalDate date = LocalDate.of(2026, 10, 12);
        when(availableSlots.getAvailableSlots(10L, date))
                .thenReturn(List.of(new TimeSlot(LocalTime.of(8, 0), LocalTime.of(8, 30))));

        mockMvc.perform(get("/api/availability/professional/10/slots").param("date", "2026-10-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startTime").value("08:00:00"));
    }

    @Test
    void getBookingWindow() throws Exception {
        when(bookingSettings.getBookingWindow()).thenReturn(new BookingWindowStatus(4, LocalDate.of(2026, 11, 2)));

        mockMvc.perform(get("/api/settings/booking-window"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingWindowWeeks").value(4))
                .andExpect(jsonPath("$.lastBookableDate").value("2026-11-02"));
    }

    @Test
    void updateBookingWindow_ZeroWeeks_ReturnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/settings/booking-window")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingWindowWeeks\": 0}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingSettings);
    }

    @Test
    void updateBookingWindow_Success() throws Exception {
        when(bookingSettings.updateBookingWindow(6)).thenReturn(new BookingWindowStatus(6, LocalDate.of(2026, 11, 16)));

        mockMvc.perform(put("/api/settings/booking-window")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingWindowWeeks\": 6}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingWindowWeeks").value(6));
    }
}
