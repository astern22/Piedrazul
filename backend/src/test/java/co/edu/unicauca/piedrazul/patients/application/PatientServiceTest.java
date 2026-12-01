package co.edu.unicauca.piedrazul.patients.application;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;
import co.edu.unicauca.piedrazul.patients.application.port.in.SavePatientCommand;
import co.edu.unicauca.piedrazul.patients.application.port.out.PatientRepositoryPort;
import co.edu.unicauca.piedrazul.patients.application.service.PatientService;
import co.edu.unicauca.piedrazul.patients.domain.model.Patient;
import co.edu.unicauca.piedrazul.users.application.port.in.UserQueryUseCase;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientServiceTest {

    @Mock
    private PatientRepositoryPort patientRepository;

    @Mock
    private UserQueryUseCase userQuery;

    private PatientService service;

    private final User ana = new User(5L, "ana", "Ana Perez", "ana@mail.com", true, "kc-5", null);

    @BeforeEach
    void setUp() {
        service = new PatientService(patientRepository, userQuery);
        when(userQuery.findByIds(anyCollection())).thenReturn(Map.of(5L, ana));
        when(userQuery.existsById(5L)).thenReturn(true);
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> {
            Patient patient = invocation.getArgument(0);
            if (patient.getId() == null) {
                patient.setId(1L);
            }
            return patient;
        });
    }

    private Patient patient(Long id, String document, Long userId) {
        return new Patient(id, userId, document, "3001234567", LocalDate.of(1990, 1, 1));
    }

    @Test
    void create_WithUser_ResolvesNameAndEmail() {
        PatientView view = service.create(new SavePatientCommand(" 1061000 ", "300", null, 5L));

        assertEquals(1L, view.id());
        assertEquals("1061000", view.documentNumber());
        assertEquals("Ana Perez", view.fullName());
        assertEquals("ana@mail.com", view.email());
    }

    @Test
    void create_WithoutUser() {
        when(userQuery.findByIds(anyCollection())).thenReturn(Map.of());

        PatientView view = service.create(new SavePatientCommand("1061000", null, null, null));

        assertNull(view.userId());
        assertNull(view.fullName());
    }

    @Test
    void create_DuplicateDocument_IsRejected() {
        when(patientRepository.existsByDocumentNumber("1061000")).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.create(new SavePatientCommand("1061000", null, null, null)));
        assertEquals("El numero de documento ya esta registrado", ex.getMessage());
        verify(patientRepository, never()).save(any());
    }

    @Test
    void create_UnknownUser_IsRejected() {
        when(userQuery.existsById(99L)).thenReturn(false);

        assertThrows(BusinessRuleException.class,
                () -> service.create(new SavePatientCommand("1061000", null, null, 99L)));
    }

    @Test
    void create_UserAlreadyPatient_IsRejected() {
        when(patientRepository.existsByUserId(5L)).thenReturn(true);

        assertThrows(BusinessRuleException.class,
                () -> service.create(new SavePatientCommand("1061000", null, null, 5L)));
    }

    @Test
    void findById_NotFound() {
        when(patientRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.findById(9L));
    }

    @Test
    void update_DocumentOfAnotherPatient_IsRejected() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient(1L, "111", null)));
        when(patientRepository.findByDocumentNumber("222")).thenReturn(Optional.of(patient(2L, "222", null)));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.update(1L, new SavePatientCommand("222", null, null, null)));
        assertEquals("El numero de documento ya pertenece a otro paciente", ex.getMessage());
    }

    @Test
    void update_UserLinkedToAnotherPatient_IsRejected() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient(1L, "111", null)));
        when(patientRepository.findByDocumentNumber("111")).thenReturn(Optional.of(patient(1L, "111", null)));
        when(patientRepository.findByUserId(5L)).thenReturn(Optional.of(patient(2L, "222", 5L)));

        assertThrows(BusinessRuleException.class,
                () -> service.update(1L, new SavePatientCommand("111", null, null, 5L)));
    }

    @Test
    void update_SavesNewData() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient(1L, "111", null)));
        when(patientRepository.findByDocumentNumber("111")).thenReturn(Optional.of(patient(1L, "111", null)));

        PatientView view = service.update(1L, new SavePatientCommand("111", "3110000000", null, null));

        assertEquals("3110000000", view.phone());
    }

    @Test
    void delete_NotFound() {
        when(patientRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.delete(9L));
        verify(patientRepository, never()).deleteById(any());
    }

    @Test
    void findForAuthenticatedUser_ReturnsLinkedPatient() {
        when(userQuery.findAuthenticatedUser("kc-5", "ana")).thenReturn(Optional.of(ana));
        when(patientRepository.findByUserId(5L)).thenReturn(Optional.of(patient(1L, "111", 5L)));

        PatientView view = service.findForAuthenticatedUser("kc-5", "ana");

        assertEquals(1L, view.id());
        assertEquals("Ana Perez", view.fullName());
    }

    @Test
    void findForAuthenticatedUser_WithoutPatientRecord_IsNotFound() {
        when(userQuery.findAuthenticatedUser("kc-5", "ana")).thenReturn(Optional.of(ana));
        when(patientRepository.findByUserId(5L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> service.findForAuthenticatedUser("kc-5", "ana"));
        assertEquals("No se encontro un paciente vinculado a tu usuario", ex.getMessage());
    }

    @Test
    void linkAccount_CreatesRecordWhenMissing() {
        when(patientRepository.findByDocumentNumber("1061000")).thenReturn(Optional.empty());

        service.linkAccount(" 1061000 ", 5L);

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals("1061000", captor.getValue().getDocumentNumber());
        assertEquals(5L, captor.getValue().getUserId());
    }

    @Test
    void linkAccount_ReusesRecordCreatedByScheduler() {
        Patient existing = patient(3L, "1061000", null);
        when(patientRepository.findByDocumentNumber("1061000")).thenReturn(Optional.of(existing));

        service.linkAccount("1061000", 5L);

        verify(patientRepository).save(existing);
        assertEquals(5L, existing.getUserId());
    }

    @Test
    void hasLinkedAccount() {
        when(patientRepository.findByDocumentNumber("111")).thenReturn(Optional.of(patient(1L, "111", 5L)));
        when(patientRepository.findByDocumentNumber("222")).thenReturn(Optional.of(patient(2L, "222", null)));

        assertTrue(service.hasLinkedAccount("111"));
        assertFalse(service.hasLinkedAccount("222"));
        assertFalse(service.hasLinkedAccount("333"));
    }

    @Test
    void findByIds_IndexesById() {
        when(patientRepository.findAllByIds(any())).thenReturn(List.of(patient(1L, "111", 5L)));

        assertEquals("111", service.findByIds(List.of(1L)).get(1L).documentNumber());
    }
}
