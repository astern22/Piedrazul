package co.edu.unicauca.piedrazul.professionals.application;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.CreateProfessionalCommand;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.professionals.application.port.in.RegisterProfessionalCommand;
import co.edu.unicauca.piedrazul.professionals.application.port.out.ProfessionalRepositoryPort;
import co.edu.unicauca.piedrazul.professionals.application.port.out.SpecialtyRepositoryPort;
import co.edu.unicauca.piedrazul.professionals.application.service.ProfessionalService;
import co.edu.unicauca.piedrazul.professionals.domain.model.Professional;
import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;
import co.edu.unicauca.piedrazul.users.application.port.in.AccountProvisioningUseCase;
import co.edu.unicauca.piedrazul.users.application.port.in.UserQueryUseCase;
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
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProfessionalServiceTest {

    @Mock
    private ProfessionalRepositoryPort professionalRepository;

    @Mock
    private SpecialtyRepositoryPort specialtyRepository;

    @Mock
    private UserQueryUseCase userQuery;

    @Mock
    private AccountProvisioningUseCase accountProvisioning;

    private ProfessionalService service;

    private final User doctor = new User(5L, "medico1", "Dra. Laura Gomez", "laura@mail.com", true, "kc-5", null);

    @BeforeEach
    void setUp() {
        service = new ProfessionalService(professionalRepository, specialtyRepository, userQuery, accountProvisioning);
        when(userQuery.findByIds(anyCollection())).thenReturn(Map.of(5L, doctor));
        when(userQuery.existsById(5L)).thenReturn(true);
        when(specialtyRepository.existsById(2L)).thenReturn(true);
        when(specialtyRepository.findAllByIds(anyCollection())).thenReturn(List.of(new Specialty(2L, "Pediatria")));
        when(professionalRepository.save(any(Professional.class))).thenAnswer(invocation -> {
            Professional professional = invocation.getArgument(0);
            if (professional.getId() == null) {
                professional.setId(10L);
            }
            return professional;
        });
    }

    @Test
    void create_ReturnsViewWithNameAndSpecialty() {
        ProfessionalView view = service.create(new CreateProfessionalCommand(5L, 2L, 30));

        assertEquals(10L, view.id());
        assertEquals("Dra. Laura Gomez", view.fullName());
        assertEquals("Pediatria", view.specialtyName());
        assertTrue(view.active());
    }

    @Test
    void create_UserAlreadyProfessional_IsRejected() {
        when(professionalRepository.existsByUserId(5L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.create(new CreateProfessionalCommand(5L, 2L, 30)));
        verify(professionalRepository, never()).save(any());
    }

    @Test
    void register_CreatesProfessionalAccountAndProfessional() {
        when(accountProvisioning.createAccount(any())).thenReturn(doctor);

        ProfessionalView view = service.register(new RegisterProfessionalCommand(
                "Dra. Laura Gomez", "medico1", "laura@mail.com", "secreto1", 2L, 30));

        assertEquals(5L, view.userId());
        verify(accountProvisioning).createAccount(argThat(cmd -> cmd.role() == RoleName.PROFESSIONAL));
    }

    @Test
    void register_UnknownSpecialty_DoesNotCreateAccount() {
        when(specialtyRepository.existsById(99L)).thenReturn(false);

        assertThrows(BusinessRuleException.class, () -> service.register(new RegisterProfessionalCommand(
                "Dra. Laura Gomez", "medico1", "laura@mail.com", "secreto1", 99L, 30)));
        verifyNoInteractions(accountProvisioning);
    }

    @Test
    void register_InvalidInterval_DoesNotCreateAccount() {
        assertThrows(BusinessRuleException.class, () -> service.register(new RegisterProfessionalCommand(
                "Dra. Laura Gomez", "medico1", "laura@mail.com", "secreto1", 2L, 1)));
        verifyNoInteractions(accountProvisioning);
    }

    @Test
    void register_SaveFails_DiscardsAccount() {
        when(accountProvisioning.createAccount(any())).thenReturn(doctor);
        when(professionalRepository.save(any())).thenThrow(new RuntimeException("BD caida"));

        assertThrows(RuntimeException.class, () -> service.register(new RegisterProfessionalCommand(
                "Dra. Laura Gomez", "medico1", "laura@mail.com", "secreto1", 2L, 30)));
        verify(accountProvisioning).discardAccount(doctor);
    }

    @Test
    void updateAppointmentInterval_Success() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(new Professional(10L, 5L, 2L, 30, true)));

        assertEquals(45, service.updateAppointmentInterval(10L, 45).appointmentIntervalMinutes());
    }

    @Test
    void updateAppointmentInterval_Inactive_IsRejected() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(new Professional(10L, 5L, 2L, 30, false)));

        assertThrows(BusinessRuleException.class, () -> service.updateAppointmentInterval(10L, 45));
        verify(professionalRepository, never()).save(any());
    }

    @Test
    void findById_NotFound() {
        when(professionalRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void findByIds_IndexesViewsById() {
        when(professionalRepository.findAllByIds(any())).thenReturn(List.of(new Professional(10L, 5L, 2L, 30, true)));

        Map<Long, ProfessionalView> views = service.findByIds(List.of(10L));

        assertEquals("Dra. Laura Gomez", views.get(10L).displayName());
    }

    @Test
    void displayName_FallsBackToIdWhenAccountIsMissing() {
        ProfessionalView view = new ProfessionalView(10L, 5L, null, 2L, null, 30, true);

        assertEquals("Profesional #10", view.displayName());
    }
}
