package co.edu.unicauca.piedrazul.users.application;

import co.edu.unicauca.piedrazul.patients.application.port.in.LinkPatientAccountUseCase;
import co.edu.unicauca.piedrazul.patients.domain.exception.PatientDomainException;
import co.edu.unicauca.piedrazul.security.KeycloakAdminClient;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.RoleEntity;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.RoleRepository;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.UserEntity;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.UserRepository;
import co.edu.unicauca.piedrazul.users.presentation.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegisterUserServiceTest {

    private static final String DOCUMENT_NUMBER = "1061789234";
    private static final String KEYCLOAK_ID = "kc-user-id-1";

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private LinkPatientAccountUseCase patientAccounts;

    @Mock
    private KeycloakAdminClient keycloakAdminClient;

    @InjectMocks
    private RegisterUserService registerUserService;

    private RegisterRequest request;
    private RoleEntity patientRole;

    @BeforeEach
    void setUp() {
        request = new RegisterRequest(
                "juanperez", "Secret123!", "Juan Perez", "juan@example.com", DOCUMENT_NUMBER);
        patientRole = new RoleEntity();
        patientRole.setName("PATIENT");
    }

    private void stubSuccessfulUserCreation() {
        when(roleRepository.findByName("PATIENT")).thenReturn(Optional.of(patientRole));
        when(keycloakAdminClient.createUser(
                "juanperez", "juan@example.com", "Juan Perez", "Secret123!", "PATIENT"))
                .thenReturn(KEYCLOAK_ID);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity u = invocation.getArgument(0);
            u.setId(10L);
            return u;
        });
    }

    @Test
    void testRegister_Success_CreatesNewPatient() {
        stubSuccessfulUserCreation();

        UserEntity result = registerUserService.register(request);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals("juanperez", result.getUsername());
        assertEquals("Juan Perez", result.getFullName());
        assertEquals("juan@example.com", result.getEmail());
        // La contrasena real vive en Keycloak, no en la base de datos
        assertEquals(KeycloakAdminClient.LOCAL_PASSWORD_PLACEHOLDER, result.getPassword());
        assertTrue(result.isEnabled());
        assertTrue(result.getRoles().contains(patientRole));

        verify(keycloakAdminClient).createUser(
                "juanperez", "juan@example.com", "Juan Perez", "Secret123!", "PATIENT");
        verify(roleRepository).findByName("PATIENT");
        verify(userRepository).save(any(UserEntity.class));
        verify(keycloakAdminClient, never()).deleteUser(any());

        verify(patientAccounts).ensureDocumentAvailableForAccount(DOCUMENT_NUMBER);
        verify(patientAccounts).linkAccount(DOCUMENT_NUMBER, 10L);
    }

    @Test
    void testRegister_TrimsDocumentNumber() {
        RegisterRequest requestWithSpaces = new RegisterRequest(
                "juanperez", "Secret123!", "Juan Perez", "juan@example.com", "  " + DOCUMENT_NUMBER + "  ");
        stubSuccessfulUserCreation();

        registerUserService.register(requestWithSpaces);

        verify(patientAccounts).ensureDocumentAvailableForAccount(DOCUMENT_NUMBER);
        verify(patientAccounts).linkAccount(DOCUMENT_NUMBER, 10L);
    }

    @Test
    void testRegister_DocumentAlreadyHasAccount_ThrowsException() {
        doThrow(new PatientDomainException("Ya existe una cuenta asociada a este numero de documento"))
                .when(patientAccounts).ensureDocumentAvailableForAccount(DOCUMENT_NUMBER);

        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                registerUserService.register(request)
        );

        assertEquals("Ya existe una cuenta asociada a este numero de documento", exception.getMessage());
        verifyNoInteractions(keycloakAdminClient);
        verify(userRepository, never()).save(any());
        verify(patientAccounts, never()).linkAccount(any(), any());
    }

    @Test
    void testRegister_UsernameAlreadyExists_ThrowsException() {
        when(userRepository.existsByUsername("juanperez")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                registerUserService.register(request)
        );

        assertEquals("El nombre de usuario ya esta en uso", exception.getMessage());
        verifyNoInteractions(keycloakAdminClient);
        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegister_EmailAlreadyExists_ThrowsException() {
        when(userRepository.existsByEmail("juan@example.com")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                registerUserService.register(request)
        );

        assertEquals("El correo electronico ya esta registrado", exception.getMessage());
        verifyNoInteractions(keycloakAdminClient);
        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegister_RoleNotFound_ThrowsException() {
        when(roleRepository.findByName("PATIENT")).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                registerUserService.register(request)
        );

        assertEquals("Rol PATIENT no encontrado", exception.getMessage());
        verifyNoInteractions(keycloakAdminClient);
        verify(userRepository, never()).save(any());
        verify(patientAccounts, never()).linkAccount(any(), any());
    }

    @Test
    void testRegister_DatabaseFailure_RollsBackKeycloakUser() {
        when(roleRepository.findByName("PATIENT")).thenReturn(Optional.of(patientRole));
        when(keycloakAdminClient.createUser(
                "juanperez", "juan@example.com", "Juan Perez", "Secret123!", "PATIENT"))
                .thenReturn(KEYCLOAK_ID);
        when(userRepository.save(any(UserEntity.class))).thenThrow(new RuntimeException("db error"));

        assertThrows(RuntimeException.class, () -> registerUserService.register(request));

        verify(keycloakAdminClient).deleteUser(KEYCLOAK_ID);
        verify(patientAccounts, never()).linkAccount(any(), any());
    }
}
