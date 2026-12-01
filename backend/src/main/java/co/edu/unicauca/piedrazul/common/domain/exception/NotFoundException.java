package co.edu.unicauca.piedrazul.common.domain.exception;

/** El recurso solicitado no existe (HTTP 404). */
public class NotFoundException extends DomainException {

    public NotFoundException(String message) {
        super(message);
    }
}
