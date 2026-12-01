package co.edu.unicauca.piedrazul.common.domain.exception;

/** Se viola una regla de negocio o los datos no son validos (HTTP 400). */
public class BusinessRuleException extends DomainException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
