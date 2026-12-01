package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.scheduling.application.port.in.AvailableSlotsUseCase;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.dto.AvailableSlotResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/availability")
public class AvailableSlotController {

    private final AvailableSlotsUseCase availableSlots;

    public AvailableSlotController(AvailableSlotsUseCase availableSlots) {
        this.availableSlots = availableSlots;
    }

    @GetMapping("/professional/{professionalId}/slots")
    public ResponseEntity<List<AvailableSlotResponse>> getAvailableSlots(
            @PathVariable Long professionalId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        return ResponseEntity.ok(availableSlots.getAvailableSlots(professionalId, date).stream()
                .map(slot -> new AvailableSlotResponse(slot.startTime(), slot.endTime()))
                .toList());
    }
}
