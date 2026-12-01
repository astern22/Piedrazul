package co.edu.unicauca.piedrazul.patients.application.port.in;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Consultas de pacientes. */
public interface PatientQueryUseCase {

    List<PatientView> findAll();

    PatientView findById(Long id);

    PatientView findByDocumentNumber(String documentNumber);

    Optional<PatientView> findOptionalByDocumentNumber(String documentNumber);

    /** Pacientes indexados por id (los ids inexistentes no aparecen). */
    Map<Long, PatientView> findByIds(Collection<Long> ids);

    /** Paciente vinculado al nombre de usuario indicado. */
    PatientView findByUsername(String username);

    /** Paciente de la sesion actual (id de Keycloak y nombre de usuario del token). */
    PatientView findForAuthenticatedUser(String keycloakUserId, String username);
}
