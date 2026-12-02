package co.edu.unicauca.piedrazul.patients.application.port.out;

import java.util.Optional;

/** Puerto de salida para conocer el usuario autenticado en la peticion actual. */
public interface CurrentUserPort {

    /** Id local del usuario autenticado, o vacio si no se puede resolver. */
    Optional<Long> findCurrentUserId();
}
