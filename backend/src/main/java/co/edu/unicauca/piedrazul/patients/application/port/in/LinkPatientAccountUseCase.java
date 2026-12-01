package co.edu.unicauca.piedrazul.patients.application.port.in;

/**
 * Vinculacion entre un paciente y su cuenta de usuario, usada durante el
 * autoregistro de pacientes (modulo users).
 */
public interface LinkPatientAccountUseCase {

    /** Falla si ya existe una cuenta asociada al documento. */
    void ensureDocumentAvailableForAccount(String documentNumber);

    /** Vincula el usuario al paciente con ese documento, creandolo si no existe. */
    void linkAccount(String documentNumber, Long userId);
}
