package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WeeklyAvailabilityJpaRepository extends JpaRepository<WeeklyAvailabilityEntity, Long> {

    List<WeeklyAvailabilityEntity> findByProfessionalIdAndActiveTrue(Long professionalId);

    List<WeeklyAvailabilityEntity> findByProfessionalIdAndDayOfWeekAndActiveTrue(Long professionalId, Integer dayOfWeek);

    List<WeeklyAvailabilityEntity> findByProfessionalIdAndDayOfWeek(Long professionalId, Integer dayOfWeek);
}
