package co.edu.unicauca.piedrazul.users.application.port.out;

import co.edu.unicauca.piedrazul.users.domain.model.RoleName;

/**
 * Puerto de salida hacia el proveedor de identidad (Keycloak). Es el unico lugar donde
 * existen las contrasenas.
 */
public interface IdentityProviderPort {

    /**
     * Crea la cuenta con su rol de realm.
     *
     * @return el identificador de la cuenta en el proveedor
     */
    String createUser(String username, String email, String fullName, String password, RoleName role);

    /** Elimina la cuenta (se usa para compensar un alta fallida). Nunca lanza excepciones. */
    void deleteUser(String externalUserId);
}
