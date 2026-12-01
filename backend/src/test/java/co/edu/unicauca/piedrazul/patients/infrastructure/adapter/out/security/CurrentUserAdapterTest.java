package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.security;

import co.edu.unicauca.piedrazul.security.AuthenticatedUserService;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.UserEntity;
import co.edu.unicauca.piedrazul.users.infrastructure.persistence.UserRepository;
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
class CurrentUserAdapterTest {

    @Mock
    private AuthenticatedUserService authenticatedUserService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUserAdapter adapter;

    private UserEntity user;

    @BeforeEach
    void setUp() {
        user = new UserEntity();
        user.setId(2L);
        user.setUsername("juanperez");
    }

    @Test
    void foundByKeycloakId_DoesNotSync() {
        user.setKeycloakUserId("kc-123");
        when(authenticatedUserService.getKeycloakUserId()).thenReturn("kc-123");
        when(authenticatedUserService.getUsername()).thenReturn("juanperez");
        when(userRepository.findByKeycloakUserId("kc-123")).thenReturn(Optional.of(user));

        assertEquals(Optional.of(2L), adapter.findCurrentUserId());
        verify(userRepository, never()).save(any());
    }

    @Test
    void foundByUsername_SyncsKeycloakId() {
        when(authenticatedUserService.getKeycloakUserId()).thenReturn("kc-123");
        when(authenticatedUserService.getUsername()).thenReturn("juanperez");
        when(userRepository.findByKeycloakUserId("kc-123")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("juanperez")).thenReturn(Optional.of(user));

        assertEquals(Optional.of(2L), adapter.findCurrentUserId());
        assertEquals("kc-123", user.getKeycloakUserId());
        verify(userRepository).save(user);
    }

    @Test
    void noAuthentication_ReturnsEmpty() {
        when(authenticatedUserService.getKeycloakUserId()).thenThrow(new IllegalStateException("sin token"));
        when(authenticatedUserService.getUsername()).thenThrow(new IllegalStateException("sin token"));

        assertTrue(adapter.findCurrentUserId().isEmpty());
        verifyNoInteractions(userRepository);
    }

    @Test
    void unknownUser_ReturnsEmpty() {
        when(authenticatedUserService.getKeycloakUserId()).thenReturn(null);
        when(authenticatedUserService.getUsername()).thenReturn("unknown");
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        assertTrue(adapter.findCurrentUserId().isEmpty());
    }
}
