package co.edu.unicauca.piedrazul.patients.domain.exception;

/** Violacion de una regla de negocio del modulo de pacientes. */
public class PatientDomainException extends RuntimeException {

    public PatientDomainException(String message) {
        super(message);
    }
}
