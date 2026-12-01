package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.professionals.application.port.out.ProfessionalRepositoryPort;
import co.edu.unicauca.piedrazul.professionals.domain.model.Professional;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Adaptador de salida: implementa el puerto de profesionales con Spring Data JPA. */
@Component
public class ProfessionalPersistenceAdapter implements ProfessionalRepositoryPort {

    private final ProfessionalJpaRepository repository;

    public ProfessionalPersistenceAdapter(ProfessionalJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Professional save(Professional professional) {
        ProfessionalEntity entity = new ProfessionalEntity();
        entity.setId(professional.getId());
        entity.setUserId(professional.getUserId());
        entity.setSpecialtyId(professional.getSpecialtyId());
        entity.setAppointmentIntervalMinutes(professional.getAppointmentIntervalMinutes());
        entity.setActive(professional.isActive());
        return toDomain(repository.saveAndFlush(entity));
    }

    @Override
    public Optional<Professional> findById(Long id) {
        return repository.findById(id).map(ProfessionalPersistenceAdapter::toDomain);
    }

    @Override
    public List<Professional> findAll() {
        return repository.findAll().stream().map(ProfessionalPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Professional> findAllByIds(Collection<Long> ids) {
        return repository.findAllById(ids).stream().map(ProfessionalPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Professional> findActive() {
        return repository.findByActiveTrue().stream().map(ProfessionalPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Professional> findBySpecialtyId(Long specialtyId) {
        return repository.findBySpecialtyId(specialtyId).stream()
                .map(ProfessionalPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public boolean existsByUserId(Long userId) {
        return repository.existsByUserId(userId);
    }

    static Professional toDomain(ProfessionalEntity entity) {
        return new Professional(
                entity.getId(),
                entity.getUserId(),
                entity.getSpecialtyId(),
                entity.getAppointmentIntervalMinutes(),
                Boolean.TRUE.equals(entity.getActive()));
    }
}
