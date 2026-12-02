package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.user;

import java.util.Optional;

import org.springframework.stereotype.Component;

import co.edu.unicauca.piedrazul.patients.application.port.out.UserAccountPort;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.UserEntity;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.UserRepository;

/** Adaptador de salida hacia el modulo users. */
@Component
public class UserAccountAdapter implements UserAccountPort {

    private final UserRepository userRepository;

    public UserAccountAdapter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public boolean existsById(Long userId) {
        return userRepository.existsById(userId);
    }

    @Override
    public Optional<UserContact> findContactById(Long userId) {
        return userRepository.findById(userId)
                .map(user -> new UserContact(user.getFullName(), user.getEmail()));
    }

    @Override
    public Optional<Long> findUserIdByUsername(String username) {
        return userRepository.findByUsername(username).map(UserEntity::getId);
    }
}
