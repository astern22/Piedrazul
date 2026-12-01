package co.edu.unicauca.piedrazul.users.application.port.in;

import co.edu.unicauca.piedrazul.users.domain.model.User;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/** Consultas sobre usuarios que necesitan los demas modulos. */
public interface UserQueryUseCase {

    Optional<User> findById(Long id);

    Optional<User> findByUsername(String username);

    boolean existsById(Long id);

    /** Usuarios indexados por id (los ids inexistentes no aparecen). */
    Map<Long, User> findByIds(Collection<Long> ids);

    /**
     * Resuelve el usuario de la sesion: primero por el id de Keycloak ({@code sub}) y, si el
     * perfil aun no estaba enlazado, por el nombre de usuario (y lo enlaza).
     */
    Optional<User> findAuthenticatedUser(String keycloakUserId, String username);
}
