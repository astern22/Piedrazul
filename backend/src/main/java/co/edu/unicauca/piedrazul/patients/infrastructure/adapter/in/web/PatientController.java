package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.common.infrastructure.security.AuthenticatedUserService;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientManagementUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientQueryUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.SavePatientCommand;
import co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto.PatientRequest;
import co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto.PatientResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientManagementUseCase patientManagement;
    private final PatientQueryUseCase patientQuery;
    private final AuthenticatedUserService authenticatedUser;

    public PatientController(PatientManagementUseCase patientManagement,
                             PatientQueryUseCase patientQuery,
                             AuthenticatedUserService authenticatedUser) {
        this.patientManagement = patientManagement;
        this.patientQuery = patientQuery;
        this.authenticatedUser = authenticatedUser;
    }

    @PostMapping
    public ResponseEntity<PatientResponse> create(@Valid @RequestBody PatientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(PatientResponse.from(patientManagement.create(toCommand(request))));
    }

    @GetMapping
    public ResponseEntity<List<PatientResponse>> findAll() {
        return ResponseEntity.ok(patientQuery.findAll().stream().map(PatientResponse::from).toList());
    }

    /** Ficha del paciente de la sesion actual (se resuelve desde el token). */
    @GetMapping("/me")
    public ResponseEntity<PatientResponse> findByCurrentUser() {
        return ResponseEntity.ok(PatientResponse.from(patientQuery.findForAuthenticatedUser(
                authenticatedUser.findKeycloakUserId().orElse(null),
                authenticatedUser.getUsername())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(PatientResponse.from(patientQuery.findById(id)));
    }

    @GetMapping("/document/{documentNumber}")
    public ResponseEntity<PatientResponse> findByDocumentNumber(@PathVariable String documentNumber) {
        return ResponseEntity.ok(PatientResponse.from(patientQuery.findByDocumentNumber(documentNumber)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientResponse> update(@PathVariable Long id,
                                                  @Valid @RequestBody PatientRequest request) {
        return ResponseEntity.ok(PatientResponse.from(patientManagement.update(id, toCommand(request))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        patientManagement.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static SavePatientCommand toCommand(PatientRequest request) {
        return new SavePatientCommand(
                request.documentNumber(), request.phone(), request.birthDate(), request.userId());
    }
}
