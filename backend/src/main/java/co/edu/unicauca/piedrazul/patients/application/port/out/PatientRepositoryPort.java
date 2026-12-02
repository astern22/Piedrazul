package co.edu.unicauca.piedrazul.patients.application.port.out;

import java.util.List;
import java.util.Optional;

import co.edu.unicauca.piedrazul.patients.domain.model.Patient;

/** Puerto de salida para la persistencia de pacientes. */
public interface PatientRepositoryPort {

    Patient save(Patient patient);

    Optional<Patient> findById(Long id);

    Optional<Patient> findByDocumentNumber(String documentNumber);

    Optional<Patient> findByUserId(Long userId);

    List<Patient> findAll();

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByUserId(Long userId);

    void deleteById(Long id);
}
