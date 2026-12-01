package co.edu.unicauca.piedrazul.professionals.application.port.out;

import co.edu.unicauca.piedrazul.professionals.domain.model.Professional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Puerto de salida: persistencia de profesionales. */
public interface ProfessionalRepositoryPort {

    Professional save(Professional professional);

    Optional<Professional> findById(Long id);

    List<Professional> findAll();

    List<Professional> findAllByIds(Collection<Long> ids);

    List<Professional> findActive();

    List<Professional> findBySpecialtyId(Long specialtyId);

    boolean existsByUserId(Long userId);
}
