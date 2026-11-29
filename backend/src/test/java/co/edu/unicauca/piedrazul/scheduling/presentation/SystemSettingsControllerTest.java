package co.edu.unicauca.piedrazul.scheduling.presentation;

import co.edu.unicauca.piedrazul.common.GlobalExceptionHandler;
import co.edu.unicauca.piedrazul.scheduling.application.SystemSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SystemSettingsControllerTest {

    private MockMvc mockMvc;

    @Mock
    private SystemSettingsService service;

    @InjectMocks
    private SystemSettingsController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void testGetBookingWindow() throws Exception {
        when(service.getBookingWindowWeeks()).thenReturn(4);

        mockMvc.perform(get("/api/settings/booking-window"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingWindowWeeks").value(4))
                .andExpect(jsonPath("$.lastBookableDate")
                        .value(LocalDate.now().plusWeeks(4).toString()));
    }

    @Test
    void testUpdateBookingWindow_Success() throws Exception {
        when(service.updateBookingWindowWeeks(6)).thenReturn(6);

        mockMvc.perform(put("/api/settings/booking-window")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingWindowWeeks\": 6}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingWindowWeeks").value(6))
                .andExpect(jsonPath("$.lastBookableDate")
                        .value(LocalDate.now().plusWeeks(6).toString()));

        verify(service).updateBookingWindowWeeks(6);
    }

    @Test
    void testUpdateBookingWindow_ZeroOrNegative_ReturnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/settings/booking-window")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingWindowWeeks\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        mockMvc.perform(put("/api/settings/booking-window")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingWindowWeeks\": -3}"))
                .andExpect(status().isBadRequest());

        verify(service, never()).updateBookingWindowWeeks(any());
    }

    @Test
    void testUpdateBookingWindow_MissingValue_ReturnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/settings/booking-window")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        verify(service, never()).updateBookingWindowWeeks(any());
    }
}
