package co.edu.unicauca.piedrazul.users.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.users.application.port.out.UserRepositoryPort;
import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Adaptador de salida: implementa el puerto de usuarios con Spring Data JPA. */
@Component
public class UserPersistenceAdapter implements UserRepositoryPort {

    /** Valor que se guarda en users.password: la contrasena real solo existe en Keycloak. */
    static final String LOCAL_PASSWORD_PLACEHOLDER = "{keycloak}";

    private final UserJpaRepository userJpaRepository;
    private final RoleJpaRepository roleJpaRepository;

    public UserPersistenceAdapter(UserJpaRepository userJpaRepository,
                                  RoleJpaRepository roleJpaRepository) {
        this.userJpaRepository = userJpaRepository;
        this.roleJpaRepository = roleJpaRepository;
    }

    @Override
    public User save(User user) {
        UserEntity entity = user.getId() == null
                ? new UserEntity()
                : userJpaRepository.findById(user.getId()).orElseGet(UserEntity::new);

        if (entity.getPassword() == null) {
            entity.setPassword(LOCAL_PASSWORD_PLACEHOLDER);
        }
        entity.setUsername(user.getUsername());
        entity.setFullName(user.getFullName());
        entity.setEmail(user.getEmail());
        entity.setEnabled(user.isEnabled());
        entity.setKeycloakUserId(user.getKeycloakUserId());

        Set<RoleEntity> roles = new LinkedHashSet<>();
        for (RoleName role : user.getRoles()) {
            roles.add(roleJpaRepository.findByName(role.name())
                    .orElseThrow(() -> new IllegalStateException("Rol " + role + " no encontrado")));
        }
        entity.setRoles(roles);

        // flush: si viola una restriccion unica se sabe aqui, dentro del caso de uso
        return toDomain(userJpaRepository.saveAndFlush(entity));
    }

    @Override
    public Optional<User> findById(Long id) {
        return userJpaRepository.findById(id).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public List<User> findAllByIds(Collection<Long> ids) {
        return userJpaRepository.findAllById(ids).stream()
                .map(UserPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return userJpaRepository.findByUsername(username).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<User> findByKeycloakUserId(String keycloakUserId) {
        return userJpaRepository.findByKeycloakUserId(keycloakUserId).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsById(Long id) {
        return userJpaRepository.existsById(id);
    }

    @Override
    public boolean existsByUsername(String username) {
        return userJpaRepository.existsByUsername(username);
    }

    @Override
    public boolean existsByEmail(String email) {
        return userJpaRepository.existsByEmail(email);
    }

    @Override
    public boolean roleExists(RoleName role) {
        return roleJpaRepository.existsByName(role.name());
    }

    @Override
    public List<User> findByRoleOrderByFullName(RoleName role) {
        return userJpaRepository.findByRoles_NameOrderByFullNameAsc(role.name()).stream()
                .map(UserPersistenceAdapter::toDomain)
                .toList();
    }

    static User toDomain(UserEntity entity) {
        Set<RoleName> roles = new LinkedHashSet<>();
        for (RoleEntity role : entity.getRoles()) {
            Arrays.stream(RoleName.values())
                    .filter(name -> name.name().equals(role.getName()))
                    .findFirst()
                    .ifPresent(roles::add);
        }
        return new User(
                entity.getId(),
                entity.getUsername(),
                entity.getFullName(),
                entity.getEmail(),
                entity.isEnabled(),
                entity.getKeycloakUserId(),
                roles);
    }
}
