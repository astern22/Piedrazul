package co.edu.unicauca.piedrazul.patients.application.service;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientAccountLinkUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientManagementUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientQueryUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;
import co.edu.unicauca.piedrazul.patients.application.port.in.SavePatientCommand;
import co.edu.unicauca.piedrazul.patients.application.port.out.PatientRepositoryPort;
import co.edu.unicauca.piedrazul.patients.domain.model.Patient;
import co.edu.unicauca.piedrazul.users.application.port.in.UserQueryUseCase;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class PatientService implements PatientManagementUseCase, PatientQueryUseCase, PatientAccountLinkUseCase {

    private final PatientRepositoryPort patientRepository;
    private final UserQueryUseCase userQuery;

    public PatientService(PatientRepositoryPort patientRepository, UserQueryUseCase userQuery) {
        this.patientRepository = patientRepository;
        this.userQuery = userQuery;
    }

    // ---------------------------------------------------------------- gestion

    @Override
    @Transactional
    public PatientView create(SavePatientCommand command) {
        Patient patient = Patient.create(
                command.documentNumber(), command.phone(), command.birthDate(), command.userId());

        if (patientRepository.existsByDocumentNumber(patient.getDocumentNumber())) {
            throw new BusinessRuleException("El numero de documento ya esta registrado");
        }

        if (patient.getUserId() != null) {
            requireExistingUser(patient.getUserId());
            if (patientRepository.existsByUserId(patient.getUserId())) {
                throw new BusinessRuleException("El usuario ya esta registrado como paciente");
            }
        }

        return toView(patientRepository.save(patient));
    }

    @Override
    @Transactional
    public PatientView update(Long id, SavePatientCommand command) {
        Patient patient = findPatient(id);
        Long previousUserId = patient.getUserId();

        patient.updateData(command.documentNumber(), command.phone(), command.birthDate(), command.userId());

        patientRepository.findByDocumentNumber(patient.getDocumentNumber())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BusinessRuleException("El numero de documento ya pertenece a otro paciente");
                });

        if (patient.getUserId() != null && !patient.getUserId().equals(previousUserId)) {
            requireExistingUser(patient.getUserId());
            patientRepository.findByUserId(patient.getUserId())
                    .filter(other -> !other.getId().equals(id))
                    .ifPresent(other -> {
                        throw new BusinessRuleException("El usuario ya esta vinculado a otro paciente");
                    });
        }

        return toView(patientRepository.save(patient));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findPatient(id);
        patientRepository.deleteById(id);
    }

    // ---------------------------------------------------------------- consultas

    @Override
    public List<PatientView> findAll() {
        return toViews(patientRepository.findAll());
    }

    @Override
    public PatientView findById(Long id) {
        return toView(findPatient(id));
    }

    @Override
    public PatientView findByDocumentNumber(String documentNumber) {
        return findOptionalByDocumentNumber(documentNumber)
                .orElseThrow(() -> new NotFoundException(
                        "Paciente no encontrado con documento: " + documentNumber));
    }

    @Override
    public Optional<PatientView> findOptionalByDocumentNumber(String documentNumber) {
        if (documentNumber == null || documentNumber.isBlank()) {
            return Optional.empty();
        }
        return patientRepository.findByDocumentNumber(documentNumber.trim()).map(this::toView);
    }

    @Override
    public Map<Long, PatientView> findByIds(Collection<Long> ids) {
        Map<Long, PatientView> result = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        toViews(patientRepository.findAllByIds(distinctIds))
                .forEach(view -> result.put(view.id(), view));
        return result;
    }

    @Override
    public PatientView findByUsername(String username) {
        User user = userQuery.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado: " + username));
        return toView(findByUser(user));
    }

    @Override
    @Transactional
    public PatientView findForAuthenticatedUser(String keycloakUserId, String username) {
        User user = userQuery.findAuthenticatedUser(keycloakUserId, username)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
        return toView(findByUser(user));
    }

    // ---------------------------------------------------------------- enlace de cuenta

    @Override
    public boolean hasLinkedAccount(String documentNumber) {
        if (documentNumber == null || documentNumber.isBlank()) {
            return false;
        }
        return patientRepository.findByDocumentNumber(documentNumber.trim())
                .map(Patient::hasAccount)
                .orElse(false);
    }

    @Override
    @Transactional
    public void linkAccount(String documentNumber, Long userId) {
        String document = Patient.normalizeDocument(documentNumber);
        Patient patient = patientRepository.findByDocumentNumber(document)
                .orElseGet(() -> Patient.create(document, null, null, null));
        patient.linkAccount(userId);
        patientRepository.save(patient);
    }

    // ---------------------------------------------------------------- auxiliares

    private Patient findPatient(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Paciente no encontrado con ID: " + id));
    }

    private Patient findByUser(User user) {
        return patientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No se encontro un paciente vinculado a tu usuario"));
    }

    private void requireExistingUser(Long userId) {
        if (!userQuery.existsById(userId)) {
            throw new BusinessRuleException("El usuario con ID " + userId + " no existe");
        }
    }

    private PatientView toView(Patient patient) {
        return toViews(List.of(patient)).getFirst();
    }

    /** Resuelve nombre y correo de todas las cuentas con una sola consulta. */
    private List<PatientView> toViews(List<Patient> patients) {
        Map<Long, User> users = userQuery.findByIds(patients.stream()
                .map(Patient::getUserId)
                .filter(Objects::nonNull)
                .toList());

        return patients.stream().map(patient -> {
            User user = patient.getUserId() == null ? null : users.get(patient.getUserId());
            return new PatientView(
                    patient.getId(),
                    patient.getUserId(),
                    patient.getDocumentNumber(),
                    patient.getPhone(),
                    patient.getBirthDate(),
                    user != null ? user.getFullName() : null,
                    user != null ? user.getEmail() : null);
        }).toList();
    }
}
