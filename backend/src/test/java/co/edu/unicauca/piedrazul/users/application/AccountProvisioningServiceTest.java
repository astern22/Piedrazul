package co.edu.unicauca.piedrazul.users.application;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.users.application.port.in.NewAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.out.IdentityProviderPort;
import co.edu.unicauca.piedrazul.users.application.port.out.UserRepositoryPort;
import co.edu.unicauca.piedrazul.users.application.service.AccountProvisioningService;
import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccountProvisioningServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private IdentityProviderPort identityProvider;

    private AccountProvisioningService service;

    private final NewAccountCommand command =
            new NewAccountCommand(" ana ", " ana@mail.com ", " Ana Perez ", "secreto1", RoleName.PATIENT);

    @BeforeEach
    void setUp() {
        service = new AccountProvisioningService(userRepository, identityProvider);
        when(userRepository.roleExists(any())).thenReturn(true);
        when(identityProvider.createUser(anyString(), anyString(), anyString(), anyString(), any()))
                .thenReturn("kc-123");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(7L);
            return user;
        });
    }

    @Test
    void createAccount_CreatesInKeycloakAndSavesProfile() {
        User created = service.createAccount(command);

        assertEquals(7L, created.getId());
        assertEquals("ana", created.getUsername());
        assertEquals("kc-123", created.getKeycloakUserId());
        assertTrue(created.hasRole(RoleName.PATIENT));
        verify(identityProvider).createUser("ana", "ana@mail.com", "Ana Perez", "secreto1", RoleName.PATIENT);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("ana@mail.com", captor.getValue().getEmail());
    }

    @Test
    void createAccount_UsernameTaken_DoesNotCallKeycloak() {
        when(userRepository.existsByUsername("ana")).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.createAccount(command));

        assertEquals("El nombre de usuario ya esta en uso", ex.getMessage());
        verifyNoInteractions(identityProvider);
    }

    @Test
    void createAccount_EmailTaken_DoesNotCallKeycloak() {
        when(userRepository.existsByEmail("ana@mail.com")).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.createAccount(command));

        assertEquals("El correo electronico ya esta registrado", ex.getMessage());
        verifyNoInteractions(identityProvider);
    }

    @Test
    void createAccount_RoleMissing_DoesNotCallKeycloak() {
        when(userRepository.roleExists(RoleName.PATIENT)).thenReturn(false);

        assertThrows(IllegalStateException.class, () -> service.createAccount(command));
        verifyNoInteractions(identityProvider);
    }

    @Test
    void createAccount_DatabaseFailure_RemovesKeycloakUser() {
        when(userRepository.save(any(User.class))).thenThrow(new RuntimeException("BD caida"));

        assertThrows(RuntimeException.class, () -> service.createAccount(command));

        verify(identityProvider).deleteUser("kc-123");
    }

    @Test
    void discardAccount_DeletesKeycloakUser() {
        service.discardAccount(new User(7L, "ana", "Ana", "ana@mail.com", true, "kc-123", null));

        verify(identityProvider).deleteUser("kc-123");
    }
}
