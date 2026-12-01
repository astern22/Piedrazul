package co.edu.unicauca.piedrazul.professionals.application.port.in;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Consultas de profesionales (las usan tambien agendamiento y citas). */
public interface ProfessionalQueryUseCase {

    List<ProfessionalView> findAll();

    List<ProfessionalView> findActive();

    ProfessionalView findById(Long id);

    Optional<ProfessionalView> findOptionalById(Long id);

    List<ProfessionalView> findBySpecialty(Long specialtyId);

    /** Profesionales indexados por id (los ids inexistentes no aparecen). */
    Map<Long, ProfessionalView> findByIds(Collection<Long> ids);
}
