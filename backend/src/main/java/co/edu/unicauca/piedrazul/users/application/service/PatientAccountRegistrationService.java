package co.edu.unicauca.piedrazul.users.application.service;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientAccountLinkUseCase;
import co.edu.unicauca.piedrazul.users.application.port.in.AccountProvisioningUseCase;
import co.edu.unicauca.piedrazul.users.application.port.in.NewAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.in.RegisterPatientAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.in.RegisterPatientAccountUseCase;
import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registro publico de pacientes: crea la cuenta (rol PATIENT) y la enlaza con su ficha de
 * paciente. Si el agendador ya habia creado la ficha con esa cedula, se reutiliza.
 */
@Service
public class PatientAccountRegistrationService implements RegisterPatientAccountUseCase {

    private final AccountProvisioningUseCase accountProvisioning;
    private final PatientAccountLinkUseCase patientAccountLink;

    public PatientAccountRegistrationService(AccountProvisioningUseCase accountProvisioning,
                                             PatientAccountLinkUseCase patientAccountLink) {
        this.accountProvisioning = accountProvisioning;
        this.patientAccountLink = patientAccountLink;
    }

    @Override
    @Transactional
    public User register(RegisterPatientAccountCommand command) {
        String documentNumber = command.documentNumber() == null ? "" : command.documentNumber().trim();
        if (documentNumber.isEmpty()) {
            throw new BusinessRuleException("El numero de documento es obligatorio");
        }

        if (patientAccountLink.hasLinkedAccount(documentNumber)) {
            throw new BusinessRuleException("Ya existe una cuenta asociada a este numero de documento");
        }

        User user = accountProvisioning.createAccount(new NewAccountCommand(
                command.username(),
                command.email(),
                command.fullName(),
                command.password(),
                RoleName.PATIENT));

        try {
            patientAccountLink.linkAccount(documentNumber, user.getId());
        } catch (RuntimeException e) {
            accountProvisioning.discardAccount(user);
            throw e;
        }
        return user;
    }
}
