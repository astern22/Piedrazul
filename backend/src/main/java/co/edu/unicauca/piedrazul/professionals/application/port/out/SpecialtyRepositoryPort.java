package co.edu.unicauca.piedrazul.professionals.application.port.out;

import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;

import java.util.Collection;
import java.util.List;

/** Puerto de salida: persistencia de especialidades. */
public interface SpecialtyRepositoryPort {

    Specialty save(Specialty specialty);

    List<Specialty> findAll();

    List<Specialty> findAllByIds(Collection<Long> ids);

    boolean existsById(Long id);

    boolean existsByNameIgnoreCase(String name);
}
