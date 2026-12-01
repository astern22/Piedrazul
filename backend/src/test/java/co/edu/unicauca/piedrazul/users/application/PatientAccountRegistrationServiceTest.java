package co.edu.unicauca.piedrazul.users.application;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientAccountLinkUseCase;
import co.edu.unicauca.piedrazul.users.application.port.in.AccountProvisioningUseCase;
import co.edu.unicauca.piedrazul.users.application.port.in.NewAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.in.RegisterPatientAccountCommand;
import co.edu.unicauca.piedrazul.users.application.service.PatientAccountRegistrationService;
import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientAccountRegistrationServiceTest {

    @Mock
    private AccountProvisioningUseCase accountProvisioning;

    @Mock
    private PatientAccountLinkUseCase patientAccountLink;

    private PatientAccountRegistrationService service;

    private final User createdUser = new User(7L, "ana", "Ana Perez", "ana@mail.com", true, "kc-1",
            Set.of(RoleName.PATIENT));

    @BeforeEach
    void setUp() {
        service = new PatientAccountRegistrationService(accountProvisioning, patientAccountLink);
        when(accountProvisioning.createAccount(any(NewAccountCommand.class))).thenReturn(createdUser);
    }

    private RegisterPatientAccountCommand command(String document) {
        return new RegisterPatientAccountCommand("ana", "secreto1", "Ana Perez", "ana@mail.com", document);
    }

    @Test
    void register_CreatesPatientAccountAndLinksTheRecord() {
        User user = service.register(command(" 1061000 "));

        assertSame(createdUser, user);
        verify(accountProvisioning).createAccount(argThat(cmd -> cmd.role() == RoleName.PATIENT));
        verify(patientAccountLink).linkAccount("1061000", 7L);
    }

    @Test
    void register_DocumentAlreadyHasAccount_IsRejected() {
        when(patientAccountLink.hasLinkedAccount("1061000")).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.register(command("1061000")));

        assertEquals("Ya existe una cuenta asociada a este numero de documento", ex.getMessage());
        verify(accountProvisioning, never()).createAccount(any());
    }

    @Test
    void register_WithoutDocument_IsRejected() {
        assertThrows(BusinessRuleException.class, () -> service.register(command("  ")));
        verify(accountProvisioning, never()).createAccount(any());
    }

    @Test
    void register_LinkFails_DiscardsTheNewAccount() {
        doThrow(new BusinessRuleException("fallo")).when(patientAccountLink).linkAccount("1061000", 7L);

        assertThrows(BusinessRuleException.class, () -> service.register(command("1061000")));

        verify(accountProvisioning).discardAccount(createdUser);
    }
}
