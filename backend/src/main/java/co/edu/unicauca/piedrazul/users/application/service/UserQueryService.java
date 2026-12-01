package co.edu.unicauca.piedrazul.users.application.service;

import co.edu.unicauca.piedrazul.users.application.port.in.UserQueryUseCase;
import co.edu.unicauca.piedrazul.users.application.port.out.UserRepositoryPort;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class UserQueryService implements UserQueryUseCase {

    private final UserRepositoryPort userRepository;

    public UserQueryService(UserRepositoryPort userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<User> findById(Long id) {
        return id == null ? Optional.empty() : userRepository.findById(id);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByUsername(username);
    }

    @Override
    public boolean existsById(Long id) {
        return id != null && userRepository.existsById(id);
    }

    @Override
    public Map<Long, User> findByIds(Collection<Long> ids) {
        Map<Long, User> users = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return users;
        }
        userRepository.findAllByIds(ids.stream().filter(Objects::nonNull).distinct().toList())
                .forEach(user -> users.put(user.getId(), user));
        return users;
    }

    @Override
    @Transactional
    public Optional<User> findAuthenticatedUser(String keycloakUserId, String username) {
        if (keycloakUserId != null && !keycloakUserId.isBlank()) {
            Optional<User> byKeycloakId = userRepository.findByKeycloakUserId(keycloakUserId);
            if (byKeycloakId.isPresent()) {
                return byKeycloakId;
            }
        }

        Optional<User> byUsername = findByUsername(username);
        byUsername.ifPresent(user -> {
            if (user.linkKeycloakAccount(keycloakUserId)) {
                userRepository.save(user);
            }
        });
        return byUsername;
    }
}
