package co.edu.unicauca.piedrazul.patients.application.port.out;

import co.edu.unicauca.piedrazul.patients.domain.model.Patient;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Puerto de salida: persistencia de pacientes. */
public interface PatientRepositoryPort {

    Patient save(Patient patient);

    Optional<Patient> findById(Long id);

    List<Patient> findAll();

    List<Patient> findAllByIds(Collection<Long> ids);

    Optional<Patient> findByDocumentNumber(String documentNumber);

    Optional<Patient> findByUserId(Long userId);

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByUserId(Long userId);

    void deleteById(Long id);
}
