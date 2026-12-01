package co.edu.unicauca.piedrazul.patients.application.port.in;

import java.util.List;
import java.util.Optional;

/** Consultas de pacientes. Tambien es el punto de entrada para otros modulos. */
public interface FindPatientUseCase {

    List<PatientDetails> findAll();

    PatientDetails findById(Long id);

    PatientDetails findByDocumentNumber(String documentNumber);

    Optional<PatientDetails> findOptionalByDocumentNumber(String documentNumber);

    PatientDetails findByUsername(String username);
}
