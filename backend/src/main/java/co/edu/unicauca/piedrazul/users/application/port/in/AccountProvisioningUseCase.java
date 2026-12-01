package co.edu.unicauca.piedrazul.users.application.port.in;

import co.edu.unicauca.piedrazul.users.domain.model.User;

/**
 * Crea cuentas en el proveedor de identidad y su perfil local. Lo reutilizan el registro
 * de pacientes, de agendadores y de profesionales.
 */
public interface AccountProvisioningUseCase {

    /**
     * Valida que el usuario y el correo esten libres, crea la cuenta en Keycloak y guarda el
     * perfil. Si el guardado falla, elimina la cuenta de Keycloak.
     */
    User createAccount(NewAccountCommand command);

    /**
     * Elimina de Keycloak una cuenta recien creada cuando un paso posterior del caso de uso
     * que la pidio falla (el perfil local se revierte con la transaccion).
     */
    void discardAccount(User user);
}
