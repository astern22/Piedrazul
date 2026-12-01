package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProfessionalJpaRepository extends JpaRepository<ProfessionalEntity, Long> {

    List<ProfessionalEntity> findBySpecialtyId(Long specialtyId);

    List<ProfessionalEntity> findByActiveTrue();

    boolean existsByUserId(Long userId);
}
