package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.security;

import java.util.Optional;

import org.springframework.stereotype.Component;

import co.edu.unicauca.piedrazul.patients.application.port.out.CurrentUserPort;
import co.edu.unicauca.piedrazul.security.AuthenticatedUserService;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.UserEntity;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.UserRepository;

/**
 * Resuelve el usuario local a partir del token: primero por el id de Keycloak y,
 * si no esta sincronizado, por el username (guardando entonces el id de Keycloak).
 */
@Component
public class CurrentUserAdapter implements CurrentUserPort {

    private final AuthenticatedUserService authenticatedUserService;
    private final UserRepository userRepository;

    public CurrentUserAdapter(AuthenticatedUserService authenticatedUserService, UserRepository userRepository) {
        this.authenticatedUserService = authenticatedUserService;
        this.userRepository = userRepository;
    }

    @Override
    public Optional<Long> findCurrentUserId() {
        String keycloakUserId = safely(authenticatedUserService::getKeycloakUserId);
        String username = safely(authenticatedUserService::getUsername);

        if (!isBlank(keycloakUserId)) {
            Optional<UserEntity> byKeycloakId = userRepository.findByKeycloakUserId(keycloakUserId);
            if (byKeycloakId.isPresent()) {
                return byKeycloakId.map(UserEntity::getId);
            }
        }

        if (isBlank(username)) {
            return Optional.empty();
        }

        return userRepository.findByUsername(username).map(user -> {
            if (!isBlank(keycloakUserId) && user.getKeycloakUserId() == null) {
                user.setKeycloakUserId(keycloakUserId);
                userRepository.save(user);
            }
            return user.getId();
        });
    }

    private static String safely(java.util.function.Supplier<String> supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
