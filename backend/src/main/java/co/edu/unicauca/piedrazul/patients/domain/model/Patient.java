package co.edu.unicauca.piedrazul.patients.domain.model;

import java.time.LocalDate;
import java.util.Objects;

import co.edu.unicauca.piedrazul.patients.domain.exception.PatientDomainException;

/**
 * Entidad de dominio Paciente. No depende de JPA, Spring ni de otros modulos:
 * concentra las reglas propias del paciente (normalizacion de datos y
 * vinculacion con una cuenta de usuario).
 */
public class Patient {

    private final Long id;
    private Long userId;
    private String documentNumber;
    private String phone;
    private LocalDate birthDate;

    private Patient(Long id, Long userId, String documentNumber, String phone, LocalDate birthDate) {
        this.id = id;
        this.userId = userId;
        this.documentNumber = documentNumber;
        this.phone = phone;
        this.birthDate = birthDate;
    }

    /** Crea un paciente nuevo (aun sin id) aplicando las reglas de normalizacion. */
    public static Patient create(String documentNumber, String phone, LocalDate birthDate, Long userId) {
        return new Patient(null, userId, normalizeDocumentNumber(documentNumber), normalizePhone(phone), birthDate);
    }

    /** Reconstruye un paciente ya persistido, tal como esta almacenado. */
    public static Patient restore(Long id, Long userId, String documentNumber, String phone, LocalDate birthDate) {
        return new Patient(id, userId, documentNumber, phone, birthDate);
    }

    public void updateData(String documentNumber, String phone, LocalDate birthDate, Long userId) {
        this.documentNumber = normalizeDocumentNumber(documentNumber);
        this.phone = normalizePhone(phone);
        this.birthDate = birthDate;
        this.userId = userId;
    }

    public void linkToUser(Long userId) {
        if (userId == null) {
            throw new PatientDomainException("El usuario a vincular es obligatorio");
        }
        this.userId = userId;
    }

    public boolean isLinkedToUser() {
        return userId != null;
    }

    public boolean isLinkedTo(Long otherUserId) {
        return Objects.equals(userId, otherUserId);
    }

    public boolean hasDocumentNumber(String otherDocumentNumber) {
        return otherDocumentNumber != null && documentNumber != null
                && documentNumber.equals(otherDocumentNumber.trim());
    }

    public boolean isSamePatient(Patient other) {
        return other != null && id != null && id.equals(other.id);
    }

    public static String normalizeDocumentNumber(String documentNumber) {
        if (documentNumber == null || documentNumber.isBlank()) {
            throw new PatientDomainException("El numero de documento es obligatorio");
        }
        return documentNumber.trim();
    }

    private static String normalizePhone(String phone) {
        return phone != null ? phone.trim() : null;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }
}
