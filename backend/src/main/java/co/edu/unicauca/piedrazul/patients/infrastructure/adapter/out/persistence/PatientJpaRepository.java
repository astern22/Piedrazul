package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PatientJpaRepository extends JpaRepository<PatientEntity, Long> {

    Optional<PatientEntity> findByDocumentNumber(String documentNumber);

    Optional<PatientEntity> findByUserId(Long userId);

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByUserId(Long userId);
}
