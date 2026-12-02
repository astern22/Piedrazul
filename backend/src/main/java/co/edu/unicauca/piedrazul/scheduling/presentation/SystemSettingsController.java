package co.edu.unicauca.piedrazul.scheduling.presentation;

import co.edu.unicauca.piedrazul.scheduling.application.SystemSettingsService;
import co.edu.unicauca.piedrazul.scheduling.presentation.dto.BookingWindowRequest;
import co.edu.unicauca.piedrazul.scheduling.presentation.dto.BookingWindowResponse;
import co.edu.unicauca.piedrazul.scheduling.presentation.dto.CancellationPolicyRequest;
import co.edu.unicauca.piedrazul.scheduling.presentation.dto.CancellationPolicyResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Parametros del sistema para el agendamiento autonomo.
 * Cualquier usuario autenticado puede consultarlos (el paciente necesita saber hasta que
 * fecha puede reservar); solo el ADMIN puede modificarlos (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/settings")
public class SystemSettingsController {

    private final SystemSettingsService service;

    public SystemSettingsController(SystemSettingsService service) {
        this.service = service;
    }

    @GetMapping("/booking-window")
    public ResponseEntity<BookingWindowResponse> getBookingWindow() {
        return ResponseEntity.ok(toResponse(service.getBookingWindowWeeks()));
    }

    @PutMapping("/booking-window")
    public ResponseEntity<BookingWindowResponse> updateBookingWindow(
            @Valid @RequestBody BookingWindowRequest request) {

        int weeks = service.updateBookingWindowWeeks(request.bookingWindowWeeks());

        return ResponseEntity.ok(toResponse(weeks));
    }

    /** CR-01: plazo de cancelacion vigente y motivos de la lista (cualquier usuario autenticado). */
    @GetMapping("/cancellation-policy")
    public ResponseEntity<CancellationPolicyResponse> getCancellationPolicy() {
        return ResponseEntity.ok(CancellationPolicyResponse.from(service.getCancellationPolicy()));
    }

    /** CR-01: solo el ADMIN cambia el plazo (PUT /api/settings/** exige ADMIN en SecurityConfig). */
    @PutMapping("/cancellation-policy")
    public ResponseEntity<CancellationPolicyResponse> updateCancellationPolicy(
            @Valid @RequestBody CancellationPolicyRequest request) {
        return ResponseEntity.ok(CancellationPolicyResponse.from(
                service.updateCancellationNoticeHours(request.minNoticeHours())));
    }

    private BookingWindowResponse toResponse(int weeks) {
        return new BookingWindowResponse(weeks, LocalDate.now().plusWeeks(weeks));
    }
}
