package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import co.edu.unicauca.piedrazul.patients.application.port.in.CreatePatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.DeletePatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.FindPatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.GetCurrentPatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.UpdatePatientUseCase;
import co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto.PatientRequest;
import co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto.PatientResponse;
import jakarta.validation.Valid;

/** Adaptador de entrada REST: traduce HTTP a llamadas a los casos de uso. */
@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final CreatePatientUseCase createPatient;
    private final UpdatePatientUseCase updatePatient;
    private final DeletePatientUseCase deletePatient;
    private final FindPatientUseCase findPatient;
    private final GetCurrentPatientUseCase getCurrentPatient;

    public PatientController(
            CreatePatientUseCase createPatient,
            UpdatePatientUseCase updatePatient,
            DeletePatientUseCase deletePatient,
            FindPatientUseCase findPatient,
            GetCurrentPatientUseCase getCurrentPatient) {
        this.createPatient = createPatient;
        this.updatePatient = updatePatient;
        this.deletePatient = deletePatient;
        this.findPatient = findPatient;
        this.getCurrentPatient = getCurrentPatient;
    }

    @PostMapping
    public ResponseEntity<PatientResponse> create(@Valid @RequestBody PatientRequest request) {
        PatientResponse response = PatientResponse.from(createPatient.create(request.toCommand()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<PatientResponse>> findAll() {
        return ResponseEntity.ok(findPatient.findAll().stream().map(PatientResponse::from).toList());
    }

    @GetMapping("/me")
    public ResponseEntity<PatientResponse> findByCurrentUser() {
        return ResponseEntity.ok(PatientResponse.from(getCurrentPatient.getCurrentPatient()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(PatientResponse.from(findPatient.findById(id)));
    }

    @GetMapping("/document/{documentNumber}")
    public ResponseEntity<PatientResponse> findByDocumentNumber(@PathVariable String documentNumber) {
        return ResponseEntity.ok(PatientResponse.from(findPatient.findByDocumentNumber(documentNumber)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody PatientRequest request) {
        return ResponseEntity.ok(PatientResponse.from(updatePatient.update(id, request.toCommand())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        deletePatient.delete(id);
        return ResponseEntity.noContent().build();
    }
}
