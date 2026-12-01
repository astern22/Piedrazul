package co.edu.unicauca.piedrazul.patients.application.port.in;

/** Enlace entre una ficha de paciente y su cuenta de usuario (registro web). */
public interface PatientAccountLinkUseCase {

    boolean hasLinkedAccount(String documentNumber);

    /** Enlaza la ficha con esa cedula; si no existe, la crea. */
    void linkAccount(String documentNumber, Long userId);
}
