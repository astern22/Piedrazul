package co.edu.unicauca.piedrazul.common.domain.exception;

/** Un servicio externo (por ejemplo el proveedor de identidad) no respondio (HTTP 503). */
public class ExternalServiceException extends DomainException {

    public ExternalServiceException(String message) {
        super(message);
    }
}
