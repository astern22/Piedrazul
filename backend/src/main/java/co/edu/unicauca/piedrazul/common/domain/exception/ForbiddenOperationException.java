package co.edu.unicauca.piedrazul.common.domain.exception;

/** El usuario esta autenticado pero no puede operar sobre ese recurso (HTTP 403). */
public class ForbiddenOperationException extends DomainException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
