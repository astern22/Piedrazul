package co.edu.unicauca.piedrazul.scheduling.application.port.out;

import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;

import java.util.List;
import java.util.Optional;

/** Puerto de salida: persistencia de horarios semanales. */
public interface WeeklyAvailabilityRepositoryPort {

    WeeklyAvailability save(WeeklyAvailability availability);

    Optional<WeeklyAvailability> findById(Long id);

    List<WeeklyAvailability> findActiveByProfessional(Long professionalId);

    List<WeeklyAvailability> findActiveByProfessionalAndDay(Long professionalId, Integer dayOfWeek);

    List<WeeklyAvailability> findByProfessionalAndDay(Long professionalId, Integer dayOfWeek);
}
