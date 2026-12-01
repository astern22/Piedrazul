package co.edu.unicauca.piedrazul.scheduling.application.port.in;

import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;

import java.util.List;

/** Configuracion de los horarios semanales de cada profesional (administrador). */
public interface WeeklyAvailabilityUseCase {

    WeeklyAvailability create(CreateAvailabilityCommand command);

    List<WeeklyAvailability> findByProfessional(Long professionalId);

    List<WeeklyAvailability> findByProfessionalAndDay(Long professionalId, Integer dayOfWeek);

    void deactivate(Long id);
}
