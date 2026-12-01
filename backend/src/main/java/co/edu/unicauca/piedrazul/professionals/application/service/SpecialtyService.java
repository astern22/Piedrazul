package co.edu.unicauca.piedrazul.professionals.application.service;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.SpecialtyUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.out.SpecialtyRepositoryPort;
import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SpecialtyService implements SpecialtyUseCase {

    private final SpecialtyRepositoryPort repository;

    public SpecialtyService(SpecialtyRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public Specialty create(String name) {
        Specialty specialty = Specialty.create(name);

        if (repository.existsByNameIgnoreCase(specialty.getName())) {
            throw new BusinessRuleException("La especialidad ya existe");
        }

        return repository.save(specialty);
    }

    @Override
    public List<Specialty> findAll() {
        return repository.findAll();
    }
}
