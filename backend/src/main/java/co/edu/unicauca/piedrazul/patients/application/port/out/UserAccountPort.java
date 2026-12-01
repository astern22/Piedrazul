package co.edu.unicauca.piedrazul.patients.application.port.out;

import java.util.Optional;

/** Puerto de salida hacia las cuentas de usuario (modulo users). */
public interface UserAccountPort {

    boolean existsById(Long userId);

    Optional<UserContact> findContactById(Long userId);

    Optional<Long> findUserIdByUsername(String username);

    record UserContact(String fullName, String email) {
    }
}
