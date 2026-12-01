package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.professionals.application.port.in.CreateProfessionalCommand;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalManagementUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.professionals.application.port.in.RegisterProfessionalCommand;
import co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto.AppointmentIntervalRequest;
import co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto.ProfessionalRegistrationRequest;
import co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto.ProfessionalRequest;
import co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto.ProfessionalResponse;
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
@RequestMapping("/api/professionals")
public class ProfessionalController {

    private final ProfessionalManagementUseCase professionalManagement;
    private final ProfessionalQueryUseCase professionalQuery;

    public ProfessionalController(ProfessionalManagementUseCase professionalManagement,
                                  ProfessionalQueryUseCase professionalQuery) {
        this.professionalManagement = professionalManagement;
        this.professionalQuery = professionalQuery;
    }

    @PostMapping
    public ResponseEntity<ProfessionalResponse> create(@Valid @RequestBody ProfessionalRequest request) {
        return ok(professionalManagement.create(new CreateProfessionalCommand(
                request.userId(), request.specialtyId(), request.appointmentIntervalMinutes())));
    }

    /** Registra la cuenta de usuario y el profesional en un solo paso (sin pedir IDs). */
    @PostMapping("/register")
    public ResponseEntity<ProfessionalResponse> register(
            @Valid @RequestBody ProfessionalRegistrationRequest request) {
        return ok(professionalManagement.register(new RegisterProfessionalCommand(
                request.fullName(),
                request.username(),
                request.email(),
                request.password(),
                request.specialtyId(),
                request.appointmentIntervalMinutes())));
    }

    @GetMapping
    public ResponseEntity<List<ProfessionalResponse>> findAll() {
        return ResponseEntity.ok(toResponses(professionalQuery.findAll()));
    }

    @GetMapping("/active")
    public ResponseEntity<List<ProfessionalResponse>> findActive() {
        return ResponseEntity.ok(toResponses(professionalQuery.findActive()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProfessionalResponse> findById(@PathVariable Long id) {
        return ok(professionalQuery.findById(id));
    }

    @GetMapping("/specialty/{specialtyId}")
    public ResponseEntity<List<ProfessionalResponse>> findBySpecialty(@PathVariable Long specialtyId) {
        return ResponseEntity.ok(toResponses(professionalQuery.findBySpecialty(specialtyId)));
    }

    /** Cambia la duracion de las citas de un profesional. */
    @PatchMapping("/{id}/appointment-interval")
    public ResponseEntity<ProfessionalResponse> updateAppointmentInterval(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentIntervalRequest request) {
        return ok(professionalManagement.updateAppointmentInterval(id, request.appointmentIntervalMinutes()));
    }

    private static ResponseEntity<ProfessionalResponse> ok(ProfessionalView view) {
        return ResponseEntity.ok(ProfessionalResponse.from(view));
    }

    private static List<ProfessionalResponse> toResponses(List<ProfessionalView> views) {
        return views.stream().map(ProfessionalResponse::from).toList();
    }
}
