package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import co.edu.unicauca.piedrazul.patients.application.port.out.PatientRepositoryPort;
import co.edu.unicauca.piedrazul.patients.domain.model.Patient;

/** Adaptador de salida que implementa el repositorio de pacientes con Spring Data JPA. */
@Component
public class PatientPersistenceAdapter implements PatientRepositoryPort {

    private final PatientJpaRepository jpaRepository;

    public PatientPersistenceAdapter(PatientJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Patient save(Patient patient) {
        PatientJpaEntity saved = jpaRepository.save(PatientPersistenceMapper.toEntity(patient));
        return PatientPersistenceMapper.toDomain(saved);
    }

    @Override
    public Optional<Patient> findById(Long id) {
        return jpaRepository.findById(id).map(PatientPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Patient> findByDocumentNumber(String documentNumber) {
        return jpaRepository.findByDocumentNumber(documentNumber).map(PatientPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Patient> findByUserId(Long userId) {
        return jpaRepository.findByUserId(userId).map(PatientPersistenceMapper::toDomain);
    }

    @Override
    public List<Patient> findAll() {
        return jpaRepository.findAll().stream().map(PatientPersistenceMapper::toDomain).toList();
    }

    @Override
    public boolean existsByDocumentNumber(String documentNumber) {
        return jpaRepository.existsByDocumentNumber(documentNumber);
    }

    @Override
    public boolean existsByUserId(Long userId) {
        return jpaRepository.existsByUserId(userId);
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }
}
