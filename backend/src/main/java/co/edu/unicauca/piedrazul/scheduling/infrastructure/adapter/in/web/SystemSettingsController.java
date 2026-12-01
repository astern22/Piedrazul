package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingSettingsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingWindowStatus;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.dto.BookingWindowRequest;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.dto.BookingWindowResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Parametros del sistema para el agendamiento autonomo.
 * Cualquier usuario autenticado puede consultarlos (el paciente necesita saber hasta que
 * fecha puede reservar); solo el ADMIN puede modificarlos (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/settings")
public class SystemSettingsController {

    private final BookingSettingsUseCase bookingSettings;

    public SystemSettingsController(BookingSettingsUseCase bookingSettings) {
        this.bookingSettings = bookingSettings;
    }

    @GetMapping("/booking-window")
    public ResponseEntity<BookingWindowResponse> getBookingWindow() {
        return ResponseEntity.ok(toResponse(bookingSettings.getBookingWindow()));
    }

    @PutMapping("/booking-window")
    public ResponseEntity<BookingWindowResponse> updateBookingWindow(
            @Valid @RequestBody BookingWindowRequest request) {
        return ResponseEntity.ok(toResponse(bookingSettings.updateBookingWindow(request.bookingWindowWeeks())));
    }

    private static BookingWindowResponse toResponse(BookingWindowStatus status) {
        return new BookingWindowResponse(status.bookingWindowWeeks(), status.lastBookableDate());
    }
}
