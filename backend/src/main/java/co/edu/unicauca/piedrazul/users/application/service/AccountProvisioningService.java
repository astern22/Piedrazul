package co.edu.unicauca.piedrazul.users.application.service;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.users.application.port.in.AccountProvisioningUseCase;
import co.edu.unicauca.piedrazul.users.application.port.in.NewAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.out.IdentityProviderPort;
import co.edu.unicauca.piedrazul.users.application.port.out.UserRepositoryPort;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountProvisioningService implements AccountProvisioningUseCase {

    private final UserRepositoryPort userRepository;
    private final IdentityProviderPort identityProvider;

    public AccountProvisioningService(UserRepositoryPort userRepository,
                                      IdentityProviderPort identityProvider) {
        this.userRepository = userRepository;
        this.identityProvider = identityProvider;
    }

    @Override
    @Transactional
    public User createAccount(NewAccountCommand command) {
        String username = trim(command.username());
        String email = trim(command.email());
        String fullName = trim(command.fullName());

        if (username == null || username.isEmpty()) {
            throw new BusinessRuleException("El nombre de usuario es obligatorio");
        }
        if (email == null || email.isEmpty()) {
            throw new BusinessRuleException("El correo electronico es obligatorio");
        }
        if (command.password() == null || command.password().isBlank()) {
            throw new BusinessRuleException("La contrasena es obligatoria");
        }
        if (userRepository.existsByUsername(username)) {
            throw new BusinessRuleException("El nombre de usuario ya esta en uso");
        }
        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("El correo electronico ya esta registrado");
        }
        if (command.role() == null || !userRepository.roleExists(command.role())) {
            throw new IllegalStateException("Rol " + command.role() + " no encontrado");
        }

        // La cuenta (credenciales y rol) se crea en Keycloak; aqui solo queda el perfil.
        String externalId = identityProvider.createUser(
                username, email, fullName, command.password(), command.role());

        try {
            return userRepository.save(
                    User.newAccount(username, fullName, email, externalId, command.role()));
        } catch (RuntimeException e) {
            // Si falla la base de datos no se deja una cuenta huerfana en Keycloak
            identityProvider.deleteUser(externalId);
            throw e;
        }
    }

    @Override
    public void discardAccount(User user) {
        if (user != null) {
            identityProvider.deleteUser(user.getKeycloakUserId());
        }
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
