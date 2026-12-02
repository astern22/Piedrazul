package co.edu.unicauca.piedrazul.patients.application.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import co.edu.unicauca.piedrazul.patients.application.port.in.CreatePatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.DeletePatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.FindPatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.GetCurrentPatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.LinkPatientAccountUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientCommand;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientDetails;
import co.edu.unicauca.piedrazul.patients.application.port.in.UpdatePatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.out.CurrentUserPort;
import co.edu.unicauca.piedrazul.patients.application.port.out.PatientRepositoryPort;
import co.edu.unicauca.piedrazul.patients.application.port.out.UserAccountPort;
import co.edu.unicauca.piedrazul.patients.application.port.out.UserAccountPort.UserContact;
import co.edu.unicauca.piedrazul.patients.domain.exception.PatientDomainException;
import co.edu.unicauca.piedrazul.patients.domain.exception.PatientNotFoundException;
import co.edu.unicauca.piedrazul.patients.domain.model.Patient;

/**
 * Implementa los casos de uso de pacientes. Solo conoce el dominio y los
 * puertos: la persistencia, las cuentas de usuario y la seguridad llegan
 * mediante adaptadores.
 */
@Service
public class PatientService implements
        CreatePatientUseCase,
        UpdatePatientUseCase,
        DeletePatientUseCase,
        FindPatientUseCase,
        GetCurrentPatientUseCase,
        LinkPatientAccountUseCase {

    private static final String PATIENT_NOT_LINKED = "No se encontro un paciente vinculado a tu usuario";

    private final PatientRepositoryPort patientRepository;
    private final UserAccountPort userAccounts;
    private final CurrentUserPort currentUser;

    public PatientService(
            PatientRepositoryPort patientRepository,
            UserAccountPort userAccounts,
            CurrentUserPort currentUser) {
        this.patientRepository = patientRepository;
        this.userAccounts = userAccounts;
        this.currentUser = currentUser;
    }

    @Override
    public PatientDetails create(PatientCommand command) {
        Patient patient = Patient.create(
                command.documentNumber(), command.phone(), command.birthDate(), command.userId());

        if (patientRepository.existsByDocumentNumber(patient.getDocumentNumber())) {
            throw new PatientDomainException("El numero de documento ya esta registrado");
        }

        if (patient.isLinkedToUser()) {
            requireExistingUser(patient.getUserId());
            if (patientRepository.existsByUserId(patient.getUserId())) {
                throw new PatientDomainException("El usuario ya esta registrado como paciente");
            }
        }

        return toDetails(patientRepository.save(patient));
    }

    @Override
    public PatientDetails update(Long id, PatientCommand command) {
        Patient patient = getPatient(id);

        if (!patient.hasDocumentNumber(command.documentNumber())) {
            patientRepository.findByDocumentNumber(Patient.normalizeDocumentNumber(command.documentNumber()))
                    .filter(other -> !other.isSamePatient(patient))
                    .ifPresent(other -> {
                        throw new PatientDomainException("El numero de documento ya pertenece a otro paciente");
                    });
        }

        if (command.userId() != null && !patient.isLinkedTo(command.userId())) {
            requireExistingUser(command.userId());
            patientRepository.findByUserId(command.userId())
                    .filter(other -> !other.isSamePatient(patient))
                    .ifPresent(other -> {
                        throw new PatientDomainException("El usuario ya esta vinculado a otro paciente");
                    });
        }

        patient.updateData(command.documentNumber(), command.phone(), command.birthDate(), command.userId());
        return toDetails(patientRepository.save(patient));
    }

    @Override
    public void delete(Long id) {
        Patient patient = getPatient(id);
        patientRepository.deleteById(patient.getId());
    }

    @Override
    public List<PatientDetails> findAll() {
        return patientRepository.findAll().stream()
                .map(this::toDetails)
                .toList();
    }

    @Override
    public PatientDetails findById(Long id) {
        return toDetails(getPatient(id));
    }

    @Override
    public PatientDetails findByDocumentNumber(String documentNumber) {
        return patientRepository.findByDocumentNumber(documentNumber)
                .map(this::toDetails)
                .orElseThrow(() -> new PatientNotFoundException(
                        "Paciente no encontrado con documento: " + documentNumber));
    }

    @Override
    public Optional<PatientDetails> findOptionalByDocumentNumber(String documentNumber) {
        if (documentNumber == null || documentNumber.isBlank()) {
            return Optional.empty();
        }
        return patientRepository.findByDocumentNumber(documentNumber.trim())
                .map(this::toDetails);
    }

    @Override
    public PatientDetails findByUsername(String username) {
        Long userId = userAccounts.findUserIdByUsername(username)
                .orElseThrow(() -> new PatientNotFoundException("Usuario no encontrado: " + username));
        return toDetails(getPatientLinkedTo(userId));
    }

    @Override
    public PatientDetails getCurrentPatient() {
        Long userId = currentUser.findCurrentUserId()
                .orElseThrow(() -> new PatientNotFoundException("Usuario no encontrado"));
        return toDetails(getPatientLinkedTo(userId));
    }

    @Override
    public void ensureDocumentAvailableForAccount(String documentNumber) {
        patientRepository.findByDocumentNumber(Patient.normalizeDocumentNumber(documentNumber))
                .filter(Patient::isLinkedToUser)
                .ifPresent(patient -> {
                    throw new PatientDomainException("Ya existe una cuenta asociada a este numero de documento");
                });
    }

    @Override
    public void linkAccount(String documentNumber, Long userId) {
        String normalized = Patient.normalizeDocumentNumber(documentNumber);
        Patient patient = patientRepository.findByDocumentNumber(normalized)
                .orElseGet(() -> Patient.create(normalized, null, null, null));
        patient.linkToUser(userId);
        patientRepository.save(patient);
    }

    private Patient getPatient(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException("Paciente no encontrado con ID: " + id));
    }

    private Patient getPatientLinkedTo(Long userId) {
        return patientRepository.findByUserId(userId)
                .orElseThrow(() -> new PatientNotFoundException(PATIENT_NOT_LINKED));
    }

    private void requireExistingUser(Long userId) {
        if (!userAccounts.existsById(userId)) {
            throw new PatientDomainException("El usuario con ID " + userId + " no existe");
        }
    }

    private PatientDetails toDetails(Patient patient) {
        Optional<UserContact> contact = patient.isLinkedToUser()
                ? userAccounts.findContactById(patient.getUserId())
                : Optional.empty();

        return new PatientDetails(
                patient.getId(),
                patient.getUserId(),
                patient.getDocumentNumber(),
                patient.getPhone(),
                patient.getBirthDate(),
                contact.map(UserContact::fullName).orElse(null),
                contact.map(UserContact::email).orElse(null));
    }
}
