package co.edu.unicauca.piedrazul.common.domain.exception;

/**
 * Base de las excepciones del dominio. No depende de ningun framework: el adaptador web
 * (GlobalExceptionHandler) decide el codigo HTTP de cada subtipo.
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }
}
