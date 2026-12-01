package co.edu.unicauca.piedrazul.users.application;

import co.edu.unicauca.piedrazul.users.application.port.in.AccountProvisioningUseCase;
import co.edu.unicauca.piedrazul.users.application.port.out.UserRepositoryPort;
import co.edu.unicauca.piedrazul.users.application.service.SchedulerAccountService;
import co.edu.unicauca.piedrazul.users.application.service.UserQueryService;
import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserQueryAndSchedulerServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private AccountProvisioningUseCase accountProvisioning;

    private UserQueryService userQuery;
    private SchedulerAccountService schedulerAccounts;

    @BeforeEach
    void setUp() {
        userQuery = new UserQueryService(userRepository);
        schedulerAccounts = new SchedulerAccountService(accountProvisioning, userRepository);
    }

    private User user(Long id, String username, String keycloakId) {
        return new User(id, username, "Nombre " + username, username + "@mail.com", true, keycloakId, null);
    }

    @Test
    void findAuthenticatedUser_ByKeycloakId() {
        User ana = user(1L, "ana", "kc-1");
        when(userRepository.findByKeycloakUserId("kc-1")).thenReturn(Optional.of(ana));

        assertSame(ana, userQuery.findAuthenticatedUser("kc-1", "ana").orElseThrow());
        verify(userRepository, never()).save(any());
    }

    @Test
    void findAuthenticatedUser_ByUsername_LinksKeycloakId() {
        User ana = user(1L, "ana", null);
        when(userRepository.findByKeycloakUserId("kc-1")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("ana")).thenReturn(Optional.of(ana));

        User found = userQuery.findAuthenticatedUser("kc-1", "ana").orElseThrow();

        assertEquals("kc-1", found.getKeycloakUserId());
        verify(userRepository).save(ana);
    }

    @Test
    void findAuthenticatedUser_Unknown_IsEmpty() {
        when(userRepository.findByKeycloakUserId("kc-9")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("nadie")).thenReturn(Optional.empty());

        assertTrue(userQuery.findAuthenticatedUser("kc-9", "nadie").isEmpty());
    }

    @Test
    void findByIds_IndexesById() {
        when(userRepository.findAllByIds(any())).thenReturn(List.of(user(1L, "ana", null), user(2L, "luis", null)));

        Map<Long, User> users = userQuery.findByIds(List.of(1L, 2L, 1L));

        assertEquals(2, users.size());
        assertEquals("luis", users.get(2L).getUsername());
    }

    @Test
    void createScheduler_UsesSchedulerRole() {
        when(accountProvisioning.createAccount(any())).thenReturn(user(5L, "agenda", "kc-5"));

        User created = schedulerAccounts.createScheduler("Agenda Uno", "agenda", "agenda@mail.com", "secreto1");

        assertEquals(5L, created.getId());
        verify(accountProvisioning).createAccount(argThat(cmd ->
                cmd.role() == RoleName.SCHEDULER && cmd.username().equals("agenda")));
    }

    @Test
    void findSchedulers_QueriesBySchedulerRole() {
        when(userRepository.findByRoleOrderByFullName(RoleName.SCHEDULER)).thenReturn(List.of(user(5L, "agenda", null)));

        assertEquals(1, schedulerAccounts.findSchedulers().size());
    }
}
