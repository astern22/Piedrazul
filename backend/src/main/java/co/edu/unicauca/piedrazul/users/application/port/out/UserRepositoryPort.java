package co.edu.unicauca.piedrazul.users.application.port.out;

import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
import co.edu.unicauca.piedrazul.users.domain.model.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Puerto de salida: persistencia de los perfiles de usuario. */
public interface UserRepositoryPort {

    User save(User user);

    Optional<User> findById(Long id);

    List<User> findAllByIds(Collection<Long> ids);

    Optional<User> findByUsername(String username);

    Optional<User> findByKeycloakUserId(String keycloakUserId);

    boolean existsById(Long id);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean roleExists(RoleName role);

    List<User> findByRoleOrderByFullName(RoleName role);
}
