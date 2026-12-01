package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.scheduling.application.port.out.WeeklyAvailabilityRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Adaptador de salida: horarios semanales con Spring Data JPA. */
@Component
public class WeeklyAvailabilityPersistenceAdapter implements WeeklyAvailabilityRepositoryPort {

    private final WeeklyAvailabilityJpaRepository repository;

    public WeeklyAvailabilityPersistenceAdapter(WeeklyAvailabilityJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public WeeklyAvailability save(WeeklyAvailability availability) {
        WeeklyAvailabilityEntity entity = new WeeklyAvailabilityEntity();
        entity.setId(availability.getId());
        entity.setProfessionalId(availability.getProfessionalId());
        entity.setDayOfWeek(availability.getDayOfWeek());
        entity.setStartTime(availability.getStartTime());
        entity.setEndTime(availability.getEndTime());
        entity.setActive(availability.isActive());
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<WeeklyAvailability> findById(Long id) {
        return repository.findById(id).map(WeeklyAvailabilityPersistenceAdapter::toDomain);
    }

    @Override
    public List<WeeklyAvailability> findActiveByProfessional(Long professionalId) {
        return toDomain(repository.findByProfessionalIdAndActiveTrue(professionalId));
    }

    @Override
    public List<WeeklyAvailability> findActiveByProfessionalAndDay(Long professionalId, Integer dayOfWeek) {
        return toDomain(repository.findByProfessionalIdAndDayOfWeekAndActiveTrue(professionalId, dayOfWeek));
    }

    @Override
    public List<WeeklyAvailability> findByProfessionalAndDay(Long professionalId, Integer dayOfWeek) {
        return toDomain(repository.findByProfessionalIdAndDayOfWeek(professionalId, dayOfWeek));
    }

    private static List<WeeklyAvailability> toDomain(List<WeeklyAvailabilityEntity> entities) {
        return entities.stream().map(WeeklyAvailabilityPersistenceAdapter::toDomain).toList();
    }

    static WeeklyAvailability toDomain(WeeklyAvailabilityEntity entity) {
        return new WeeklyAvailability(
                entity.getId(),
                entity.getProfessionalId(),
                entity.getDayOfWeek(),
                entity.getStartTime(),
                entity.getEndTime(),
                Boolean.TRUE.equals(entity.getActive()));
    }
}
