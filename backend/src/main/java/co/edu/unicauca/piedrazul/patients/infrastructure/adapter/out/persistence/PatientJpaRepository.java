package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientJpaRepository extends JpaRepository<PatientJpaEntity, Long> {

    Optional<PatientJpaEntity> findByDocumentNumber(String documentNumber);

    Optional<PatientJpaEntity> findByUserId(Long userId);

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByUserId(Long userId);
}
