package co.edu.unicauca.piedrazul.patients.domain.exception;

/** No existe el paciente (o el usuario) solicitado. */
public class PatientNotFoundException extends PatientDomainException {

    public PatientNotFoundException(String message) {
        super(message);
    }
}
