package co.edu.unicauca.piedrazul.patients.application.service;

import co.edu.unicauca.piedrazul.patients.application.port.in.PatientCommand;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientDetails;
import co.edu.unicauca.piedrazul.patients.application.port.out.CurrentUserPort;
import co.edu.unicauca.piedrazul.patients.application.port.out.PatientRepositoryPort;
import co.edu.unicauca.piedrazul.patients.application.port.out.UserAccountPort;
import co.edu.unicauca.piedrazul.patients.application.port.out.UserAccountPort.UserContact;
import co.edu.unicauca.piedrazul.patients.domain.exception.PatientDomainException;
import co.edu.unicauca.piedrazul.patients.domain.exception.PatientNotFoundException;
import co.edu.unicauca.piedrazul.patients.domain.model.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepositoryPort patientRepository;

    @Mock
    private UserAccountPort userAccounts;

    @Mock
    private CurrentUserPort currentUser;

    @InjectMocks
    private PatientService patientService;

    private Patient samplePatient;
    private final UserContact sampleContact = new UserContact("Juan Perez", "juan@example.com");

    @BeforeEach
    void setUp() {
        samplePatient = Patient.restore(1L, 2L, "12345678", "3001234567", LocalDate.of(1995, 5, 20));
    }

    private static Patient withId(Patient p, Long id) {
        return Patient.restore(id, p.getUserId(), p.getDocumentNumber(), p.getPhone(), p.getBirthDate());
    }

    @Test
    void testCreate_Success_WithUserId() {
        PatientCommand command = new PatientCommand(" 12345678 ", " 3001234567 ", LocalDate.of(1995, 5, 20), 2L);

        when(patientRepository.existsByDocumentNumber("12345678")).thenReturn(false);
        when(userAccounts.existsById(2L)).thenReturn(true);
        when(patientRepository.existsByUserId(2L)).thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenAnswer(i -> withId(i.getArgument(0), 1L));
        when(userAccounts.findContactById(2L)).thenReturn(Optional.of(sampleContact));

        PatientDetails response = patientService.create(command);

        assertEquals(1L, response.id());
        assertEquals("12345678", response.documentNumber());
        assertEquals("3001234567", response.phone());
        assertEquals("Juan Perez", response.fullName());
        assertEquals("juan@example.com", response.email());
    }

    @Test
    void testCreate_Success_WithoutUserId() {
        PatientCommand command = new PatientCommand("12345678", "3001234567", LocalDate.of(1995, 5, 20), null);

        when(patientRepository.existsByDocumentNumber("12345678")).thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenAnswer(i -> withId(i.getArgument(0), 1L));

        PatientDetails response = patientService.create(command);

        assertEquals(1L, response.id());
        assertNull(response.userId());
        assertNull(response.fullName());
        assertNull(response.email());
        verifyNoInteractions(userAccounts);
    }

    @Test
    void testCreate_DuplicateDocumentNumber_ThrowsException() {
        PatientCommand command = new PatientCommand("12345678", "3001234567", null, null);
        when(patientRepository.existsByDocumentNumber("12345678")).thenReturn(true);

        PatientDomainException ex = assertThrows(PatientDomainException.class, () -> patientService.create(command));
        assertEquals("El numero de documento ya esta registrado", ex.getMessage());
        verify(patientRepository, never()).save(any());
    }

    @Test
    void testCreate_UserDoesNotExist_ThrowsException() {
        PatientCommand command = new PatientCommand("12345678", "3001234567", null, 99L);
        when(patientRepository.existsByDocumentNumber("12345678")).thenReturn(false);
        when(userAccounts.existsById(99L)).thenReturn(false);

        PatientDomainException ex = assertThrows(PatientDomainException.class, () -> patientService.create(command));
        assertEquals("El usuario con ID 99 no existe", ex.getMessage());
    }

    @Test
    void testCreate_UserAlreadyRegisteredAsPatient_ThrowsException() {
        PatientCommand command = new PatientCommand("12345678", "3001234567", null, 2L);
        when(patientRepository.existsByDocumentNumber("12345678")).thenReturn(false);
        when(userAccounts.existsById(2L)).thenReturn(true);
        when(patientRepository.existsByUserId(2L)).thenReturn(true);

        PatientDomainException ex = assertThrows(PatientDomainException.class, () -> patientService.create(command));
        assertEquals("El usuario ya esta registrado como paciente", ex.getMessage());
    }

    @Test
    void testFindAll() {
        when(patientRepository.findAll()).thenReturn(List.of(samplePatient));
        when(userAccounts.findContactById(2L)).thenReturn(Optional.of(sampleContact));

        List<PatientDetails> list = patientService.findAll();

        assertEquals(1, list.size());
        assertEquals("12345678", list.getFirst().documentNumber());
    }

    @Test
    void testFindById_Found() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(samplePatient));
        when(userAccounts.findContactById(2L)).thenReturn(Optional.of(sampleContact));

        PatientDetails response = patientService.findById(1L);

        assertEquals(1L, response.id());
        assertEquals("Juan Perez", response.fullName());
    }

    @Test
    void testFindById_NotFound() {
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());

        PatientNotFoundException ex = assertThrows(PatientNotFoundException.class, () -> patientService.findById(99L));
        assertTrue(ex.getMessage().contains("Paciente no encontrado"));
    }

    @Test
    void testFindByUsername_Success() {
        when(userAccounts.findUserIdByUsername("juanperez")).thenReturn(Optional.of(2L));
        when(patientRepository.findByUserId(2L)).thenReturn(Optional.of(samplePatient));
        when(userAccounts.findContactById(2L)).thenReturn(Optional.of(sampleContact));

        PatientDetails response = patientService.findByUsername("juanperez");

        assertEquals("12345678", response.documentNumber());
    }

    @Test
    void testFindByUsername_UserNotFound() {
        when(userAccounts.findUserIdByUsername("unknown")).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(PatientNotFoundException.class, () ->
                patientService.findByUsername("unknown"));
        assertTrue(ex.getMessage().contains("Usuario no encontrado"));
    }

    @Test
    void testFindByUsername_PatientNotLinked() {
        when(userAccounts.findUserIdByUsername("juanperez")).thenReturn(Optional.of(2L));
        when(patientRepository.findByUserId(2L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(PatientNotFoundException.class, () ->
                patientService.findByUsername("juanperez"));
        assertTrue(ex.getMessage().contains("No se encontro un paciente vinculado"));
    }

    @Test
    void testFindByDocumentNumber_Found() {
        when(patientRepository.findByDocumentNumber("12345678")).thenReturn(Optional.of(samplePatient));
        when(userAccounts.findContactById(2L)).thenReturn(Optional.of(sampleContact));

        assertEquals("12345678", patientService.findByDocumentNumber("12345678").documentNumber());
    }

    @Test
    void testFindByDocumentNumber_NotFound() {
        when(patientRepository.findByDocumentNumber("0000")).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(PatientNotFoundException.class, () ->
                patientService.findByDocumentNumber("0000"));
        assertTrue(ex.getMessage().contains("Paciente no encontrado"));
    }

    @Test
    void testFindOptionalByDocumentNumber_BlankReturnsEmpty() {
        assertTrue(patientService.findOptionalByDocumentNumber("  ").isEmpty());
        verifyNoInteractions(patientRepository);
    }

    @Test
    void testUpdate_Success() {
        PatientCommand command = new PatientCommand("87654321", "3119876543", LocalDate.of(1990, 1, 1), 2L);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(samplePatient));
        when(patientRepository.findByDocumentNumber("87654321")).thenReturn(Optional.empty());
        when(patientRepository.save(any(Patient.class))).thenAnswer(i -> i.getArgument(0));
        when(userAccounts.findContactById(2L)).thenReturn(Optional.of(sampleContact));

        PatientDetails updated = patientService.update(1L, command);

        assertEquals(1L, updated.id());
        assertEquals("87654321", updated.documentNumber());
        assertEquals("3119876543", updated.phone());
        verify(userAccounts, never()).existsById(any());
    }

    @Test
    void testUpdate_NotFound() {
        PatientCommand command = new PatientCommand("87654321", null, null, null);
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> patientService.update(99L, command));
    }

    @Test
    void testUpdate_DuplicateDocumentBelongingToOtherPatient() {
        PatientCommand command = new PatientCommand("99999999", null, null, 2L);
        Patient otherPatient = Patient.restore(2L, null, "99999999", null, null);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(samplePatient));
        when(patientRepository.findByDocumentNumber("99999999")).thenReturn(Optional.of(otherPatient));

        PatientDomainException ex = assertThrows(PatientDomainException.class, () -> patientService.update(1L, command));
        assertEquals("El numero de documento ya pertenece a otro paciente", ex.getMessage());
        verify(patientRepository, never()).save(any());
    }

    @Test
    void testUpdate_UserIdDoesNotExist() {
        PatientCommand command = new PatientCommand("12345678", null, null, 100L);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(samplePatient));
        when(userAccounts.existsById(100L)).thenReturn(false);

        PatientDomainException ex = assertThrows(PatientDomainException.class, () -> patientService.update(1L, command));
        assertEquals("El usuario con ID 100 no existe", ex.getMessage());
    }

    @Test
    void testUpdate_UserAlreadyLinkedToOtherPatient() {
        PatientCommand command = new PatientCommand("12345678", null, null, 100L);
        Patient otherPatient = Patient.restore(2L, 100L, "55555555", null, null);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(samplePatient));
        when(userAccounts.existsById(100L)).thenReturn(true);
        when(patientRepository.findByUserId(100L)).thenReturn(Optional.of(otherPatient));

        PatientDomainException ex = assertThrows(PatientDomainException.class, () -> patientService.update(1L, command));
        assertEquals("El usuario ya esta vinculado a otro paciente", ex.getMessage());
    }

    @Test
    void testDelete_Success() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(samplePatient));

        patientService.delete(1L);

        verify(patientRepository).deleteById(1L);
    }

    @Test
    void testDelete_NotFound() {
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> patientService.delete(99L));
        verify(patientRepository, never()).deleteById(any());
    }

    @Test
    void testGetCurrentPatient_Success() {
        when(currentUser.findCurrentUserId()).thenReturn(Optional.of(2L));
        when(patientRepository.findByUserId(2L)).thenReturn(Optional.of(samplePatient));
        when(userAccounts.findContactById(2L)).thenReturn(Optional.of(sampleContact));

        PatientDetails result = patientService.getCurrentPatient();

        assertEquals(1L, result.id());
        assertEquals("Juan Perez", result.fullName());
    }

    @Test
    void testGetCurrentPatient_UserNotFound() {
        when(currentUser.findCurrentUserId()).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(PatientNotFoundException.class, () -> patientService.getCurrentPatient());
        assertTrue(ex.getMessage().contains("Usuario no encontrado"));
    }

    @Test
    void testGetCurrentPatient_PatientNotLinked() {
        when(currentUser.findCurrentUserId()).thenReturn(Optional.of(2L));
        when(patientRepository.findByUserId(2L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(PatientNotFoundException.class, () -> patientService.getCurrentPatient());
        assertTrue(ex.getMessage().contains("No se encontro un paciente vinculado"));
    }

    @Test
    void testEnsureDocumentAvailable_DocumentWithAccount_Throws() {
        when(patientRepository.findByDocumentNumber("12345678")).thenReturn(Optional.of(samplePatient));

        PatientDomainException ex = assertThrows(PatientDomainException.class,
                () -> patientService.ensureDocumentAvailableForAccount(" 12345678 "));
        assertEquals("Ya existe una cuenta asociada a este numero de documento", ex.getMessage());
    }

    @Test
    void testEnsureDocumentAvailable_PatientWithoutAccount_Passes() {
        Patient withoutAccount = Patient.restore(5L, null, "12345678", null, null);
        when(patientRepository.findByDocumentNumber("12345678")).thenReturn(Optional.of(withoutAccount));

        assertDoesNotThrow(() -> patientService.ensureDocumentAvailableForAccount("12345678"));
    }

    @Test
    void testLinkAccount_LinksExistingPatient() {
        Patient withoutAccount = Patient.restore(5L, null, "12345678", "300", null);
        when(patientRepository.findByDocumentNumber("12345678")).thenReturn(Optional.of(withoutAccount));

        patientService.linkAccount("12345678", 10L);

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals(5L, captor.getValue().getId());
        assertEquals(10L, captor.getValue().getUserId());
        assertEquals("300", captor.getValue().getPhone());
    }

    @Test
    void testLinkAccount_CreatesPatientWhenMissing() {
        when(patientRepository.findByDocumentNumber("12345678")).thenReturn(Optional.empty());

        patientService.linkAccount(" 12345678 ", 10L);

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertNull(captor.getValue().getId());
        assertEquals("12345678", captor.getValue().getDocumentNumber());
        assertEquals(10L, captor.getValue().getUserId());
    }
}
