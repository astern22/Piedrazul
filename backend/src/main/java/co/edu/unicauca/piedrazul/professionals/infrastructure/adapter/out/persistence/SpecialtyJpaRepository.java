package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialtyJpaRepository extends JpaRepository<SpecialtyEntity, Long> {

    boolean existsByNameIgnoreCase(String name);
}
