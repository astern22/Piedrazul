package co.edu.unicauca.piedrazul.professionals.application.service;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.CreateProfessionalCommand;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalManagementUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.professionals.application.port.in.RegisterProfessionalCommand;
import co.edu.unicauca.piedrazul.professionals.application.port.out.ProfessionalRepositoryPort;
import co.edu.unicauca.piedrazul.professionals.application.port.out.SpecialtyRepositoryPort;
import co.edu.unicauca.piedrazul.professionals.domain.model.Professional;
import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;
import co.edu.unicauca.piedrazul.users.application.port.in.AccountProvisioningUseCase;
import co.edu.unicauca.piedrazul.users.application.port.in.NewAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.in.UserQueryUseCase;
import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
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
public class ProfessionalService implements ProfessionalManagementUseCase, ProfessionalQueryUseCase {

    private final ProfessionalRepositoryPort professionalRepository;
    private final SpecialtyRepositoryPort specialtyRepository;
    private final UserQueryUseCase userQuery;
    private final AccountProvisioningUseCase accountProvisioning;

    public ProfessionalService(ProfessionalRepositoryPort professionalRepository,
                               SpecialtyRepositoryPort specialtyRepository,
                               UserQueryUseCase userQuery,
                               AccountProvisioningUseCase accountProvisioning) {
        this.professionalRepository = professionalRepository;
        this.specialtyRepository = specialtyRepository;
        this.userQuery = userQuery;
        this.accountProvisioning = accountProvisioning;
    }

    // ---------------------------------------------------------------- gestion

    @Override
    @Transactional
    public ProfessionalView create(CreateProfessionalCommand command) {
        Professional professional = Professional.create(
                command.userId(), command.specialtyId(), command.appointmentIntervalMinutes());

        if (!userQuery.existsById(command.userId())) {
            throw new BusinessRuleException("El usuario con ID " + command.userId() + " no existe");
        }
        if (professionalRepository.existsByUserId(command.userId())) {
            throw new BusinessRuleException("El usuario ya esta registrado como profesional");
        }
        requireExistingSpecialty(command.specialtyId());

        return toView(professionalRepository.save(professional));
    }

    @Override
    @Transactional
    public ProfessionalView register(RegisterProfessionalCommand command) {
        // Se valida todo lo posible antes de crear la cuenta en Keycloak
        requireExistingSpecialty(command.specialtyId());
        Professional.validateInterval(command.appointmentIntervalMinutes());

        User user = accountProvisioning.createAccount(new NewAccountCommand(
                command.username(),
                command.email(),
                command.fullName(),
                command.password(),
                RoleName.PROFESSIONAL));

        try {
            Professional professional = Professional.create(
                    user.getId(), command.specialtyId(), command.appointmentIntervalMinutes());
            return toView(professionalRepository.save(professional));
        } catch (RuntimeException e) {
            accountProvisioning.discardAccount(user);
            throw e;
        }
    }

    @Override
    @Transactional
    public ProfessionalView updateAppointmentInterval(Long id, Integer minutes) {
        Professional professional = findProfessional(id);
        professional.changeAppointmentInterval(minutes);
        return toView(professionalRepository.save(professional));
    }

    // ---------------------------------------------------------------- consultas

    @Override
    public List<ProfessionalView> findAll() {
        return toViews(professionalRepository.findAll());
    }

    @Override
    public List<ProfessionalView> findActive() {
        return toViews(professionalRepository.findActive());
    }

    @Override
    public ProfessionalView findById(Long id) {
        return toView(findProfessional(id));
    }

    @Override
    public Optional<ProfessionalView> findOptionalById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return professionalRepository.findById(id).map(this::toView);
    }

    @Override
    public List<ProfessionalView> findBySpecialty(Long specialtyId) {
        return toViews(professionalRepository.findBySpecialtyId(specialtyId));
    }

    @Override
    public Map<Long, ProfessionalView> findByIds(Collection<Long> ids) {
        Map<Long, ProfessionalView> result = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        toViews(professionalRepository.findAllByIds(distinctIds))
                .forEach(view -> result.put(view.id(), view));
        return result;
    }

    // ---------------------------------------------------------------- auxiliares

    private Professional findProfessional(Long id) {
        return professionalRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Profesional no encontrado"));
    }

    private void requireExistingSpecialty(Long specialtyId) {
        if (specialtyId == null || !specialtyRepository.existsById(specialtyId)) {
            throw new BusinessRuleException("La especialidad seleccionada no existe");
        }
    }

    private ProfessionalView toView(Professional professional) {
        return toViews(List.of(professional)).getFirst();
    }

    /** Resuelve nombres y especialidades con una consulta por tipo (sin N+1). */
    private List<ProfessionalView> toViews(List<Professional> professionals) {
        Map<Long, User> users = userQuery.findByIds(professionals.stream()
                .map(Professional::getUserId)
                .filter(Objects::nonNull)
                .toList());

        Map<Long, String> specialtyNames = new HashMap<>();
        List<Long> specialtyIds = professionals.stream()
                .map(Professional::getSpecialtyId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (!specialtyIds.isEmpty()) {
            for (Specialty specialty : specialtyRepository.findAllByIds(specialtyIds)) {
                specialtyNames.put(specialty.getId(), specialty.getName());
            }
        }

        return professionals.stream().map(professional -> {
            User user = professional.getUserId() == null ? null : users.get(professional.getUserId());
            return new ProfessionalView(
                    professional.getId(),
                    professional.getUserId(),
                    user != null ? user.getFullName() : null,
                    professional.getSpecialtyId(),
                    specialtyNames.get(professional.getSpecialtyId()),
                    professional.getAppointmentIntervalMinutes(),
                    professional.isActive());
        }).toList();
    }
}
