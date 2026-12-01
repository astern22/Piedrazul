package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.professionals.application.port.out.SpecialtyRepositoryPort;
import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/** Adaptador de salida: implementa el puerto de especialidades con Spring Data JPA. */
@Component
public class SpecialtyPersistenceAdapter implements SpecialtyRepositoryPort {

    private final SpecialtyJpaRepository repository;

    public SpecialtyPersistenceAdapter(SpecialtyJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Specialty save(Specialty specialty) {
        SpecialtyEntity entity = new SpecialtyEntity();
        entity.setId(specialty.getId());
        entity.setName(specialty.getName());
        return toDomain(repository.saveAndFlush(entity));
    }

    @Override
    public List<Specialty> findAll() {
        return repository.findAll().stream().map(SpecialtyPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Specialty> findAllByIds(Collection<Long> ids) {
        return repository.findAllById(ids).stream().map(SpecialtyPersistenceAdapter::toDomain).toList();
    }

    @Override
    public boolean existsById(Long id) {
        return repository.existsById(id);
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return repository.existsByNameIgnoreCase(name);
    }

    static Specialty toDomain(SpecialtyEntity entity) {
        return new Specialty(entity.getId(), entity.getName());
    }
}
