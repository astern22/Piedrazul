package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.patients.application.port.out.PatientRepositoryPort;
import co.edu.unicauca.piedrazul.patients.domain.model.Patient;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Adaptador de salida: implementa el puerto de pacientes con Spring Data JPA. */
@Component
public class PatientPersistenceAdapter implements PatientRepositoryPort {

    private final PatientJpaRepository repository;

    public PatientPersistenceAdapter(PatientJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Patient save(Patient patient) {
        return toDomain(repository.saveAndFlush(toEntity(patient)));
    }

    @Override
    public Optional<Patient> findById(Long id) {
        return repository.findById(id).map(PatientPersistenceAdapter::toDomain);
    }

    @Override
    public List<Patient> findAll() {
        return repository.findAll().stream().map(PatientPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Patient> findAllByIds(Collection<Long> ids) {
        return repository.findAllById(ids).stream().map(PatientPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<Patient> findByDocumentNumber(String documentNumber) {
        return repository.findByDocumentNumber(documentNumber).map(PatientPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Patient> findByUserId(Long userId) {
        return repository.findByUserId(userId).map(PatientPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsByDocumentNumber(String documentNumber) {
        return repository.existsByDocumentNumber(documentNumber);
    }

    @Override
    public boolean existsByUserId(Long userId) {
        return repository.existsByUserId(userId);
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }

    static Patient toDomain(PatientEntity entity) {
        return new Patient(
                entity.getId(),
                entity.getUserId(),
                entity.getDocumentNumber(),
                entity.getPhone(),
                entity.getBirthDate());
    }

    static PatientEntity toEntity(Patient patient) {
        return new PatientEntity(
                patient.getId(),
                patient.getUserId(),
                patient.getDocumentNumber(),
                patient.getPhone(),
                patient.getBirthDate());
    }
}
