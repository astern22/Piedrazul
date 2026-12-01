package co.edu.unicauca.piedrazul.common.domain.exception;

/** La operacion choca con el estado actual, por ejemplo una franja ya reservada (HTTP 409). */
public class ConflictException extends DomainException {

    public ConflictException(String message) {
        super(message);
    }
}
