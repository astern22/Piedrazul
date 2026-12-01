package co.edu.unicauca.piedrazul.scheduling.application.service;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.CreateAvailabilityCommand;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.WeeklyAvailabilityUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.out.WeeklyAvailabilityRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WeeklyAvailabilityService implements WeeklyAvailabilityUseCase {

    private final WeeklyAvailabilityRepositoryPort repository;
    private final ProfessionalQueryUseCase professionalQuery;

    public WeeklyAvailabilityService(WeeklyAvailabilityRepositoryPort repository,
                                     ProfessionalQueryUseCase professionalQuery) {
        this.repository = repository;
        this.professionalQuery = professionalQuery;
    }

    @Override
    @Transactional
    public WeeklyAvailability create(CreateAvailabilityCommand command) {
        WeeklyAvailability availability = WeeklyAvailability.create(
                command.professionalId(), command.dayOfWeek(), command.startTime(), command.endTime());

        // Solo se configura la disponibilidad de profesionales que existen y estan activos
        ProfessionalView professional = professionalQuery.findOptionalById(command.professionalId())
                .orElseThrow(() -> new NotFoundException("Profesional no encontrado"));
        if (!professional.isActive()) {
            throw new BusinessRuleException(
                    "El profesional no se encuentra activo. No se puede configurar su disponibilidad.");
        }

        // Un profesional no puede tener dos horarios que se solapen el mismo dia.
        repository.findActiveByProfessionalAndDay(command.professionalId(), command.dayOfWeek())
                .stream()
                .filter(existing -> existing.overlaps(command.startTime(), command.endTime()))
                .findFirst()
                .ifPresent(existing -> {
                    throw new BusinessRuleException("El horario se cruza con otro ya registrado ("
                            + existing.getStartTime() + " - " + existing.getEndTime() + ")");
                });

        return repository.save(availability);
    }

    @Override
    public List<WeeklyAvailability> findByProfessional(Long professionalId) {
        return repository.findActiveByProfessional(professionalId);
    }

    @Override
    public List<WeeklyAvailability> findByProfessionalAndDay(Long professionalId, Integer dayOfWeek) {
        return repository.findByProfessionalAndDay(professionalId, dayOfWeek);
    }

    @Override
    @Transactional
    public void deactivate(Long id) {
        WeeklyAvailability availability = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Disponibilidad no encontrada"));
        availability.deactivate();
        repository.save(availability);
    }
}
