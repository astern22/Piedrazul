package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.scheduling.application.port.in.CreateAvailabilityCommand;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.WeeklyAvailabilityUseCase;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.dto.WeeklyAvailabilityRequest;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.dto.WeeklyAvailabilityResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/availability")
public class WeeklyAvailabilityController {

    private final WeeklyAvailabilityUseCase weeklyAvailability;

    public WeeklyAvailabilityController(WeeklyAvailabilityUseCase weeklyAvailability) {
        this.weeklyAvailability = weeklyAvailability;
    }

    @PostMapping
    public ResponseEntity<WeeklyAvailabilityResponse> create(@Valid @RequestBody WeeklyAvailabilityRequest request) {
        return ResponseEntity.ok(WeeklyAvailabilityResponse.from(weeklyAvailability.create(
                new CreateAvailabilityCommand(
                        request.professionalId(), request.dayOfWeek(), request.startTime(), request.endTime()))));
    }

    @GetMapping("/professional/{professionalId}")
    public ResponseEntity<List<WeeklyAvailabilityResponse>> findByProfessional(@PathVariable Long professionalId) {
        return ResponseEntity.ok(weeklyAvailability.findByProfessional(professionalId).stream()
                .map(WeeklyAvailabilityResponse::from)
                .toList());
    }

    @GetMapping("/professional/{professionalId}/day/{dayOfWeek}")
    public ResponseEntity<List<WeeklyAvailabilityResponse>> findByProfessionalAndDay(
            @PathVariable Long professionalId,
            @PathVariable Integer dayOfWeek) {
        return ResponseEntity.ok(weeklyAvailability.findByProfessionalAndDay(professionalId, dayOfWeek).stream()
                .map(WeeklyAvailabilityResponse::from)
                .toList());
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        weeklyAvailability.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
