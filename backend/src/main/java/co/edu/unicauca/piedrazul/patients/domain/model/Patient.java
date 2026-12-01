package co.edu.unicauca.piedrazul.patients.domain.model;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Ficha de un paciente. Puede existir sin cuenta de usuario (la crea el agendador) y
 * enlazarse despues, cuando el paciente se registra en la web con la misma cedula.
 */
public class Patient {

    public static final int MAX_DOCUMENT_LENGTH = 20;
    public static final int MAX_PHONE_LENGTH = 20;

    private Long id;
    private Long userId;
    private String documentNumber;
    private String phone;
    private LocalDate birthDate;

    public Patient(Long id, Long userId, String documentNumber, String phone, LocalDate birthDate) {
        this.id = id;
        this.userId = userId;
        this.documentNumber = documentNumber;
        this.phone = phone;
        this.birthDate = birthDate;
    }

    public static Patient create(String documentNumber, String phone, LocalDate birthDate, Long userId) {
        Patient patient = new Patient(null, null, null, null, null);
        patient.updateData(documentNumber, phone, birthDate, userId);
        return patient;
    }

    public void updateData(String documentNumber, String phone, LocalDate birthDate, Long userId) {
        this.documentNumber = normalizeDocument(documentNumber);
        this.phone = normalizePhone(phone);
        if (birthDate != null && birthDate.isAfter(LocalDate.now())) {
            throw new BusinessRuleException("La fecha de nacimiento no puede ser futura");
        }
        this.birthDate = birthDate;
        this.userId = userId;
    }

    /** Enlaza la ficha con una cuenta de usuario. Una ficha solo puede tener una cuenta. */
    public void linkAccount(Long newUserId) {
        if (newUserId == null) {
            throw new BusinessRuleException("El usuario a enlazar es obligatorio");
        }
        if (userId != null && !userId.equals(newUserId)) {
            throw new BusinessRuleException("Ya existe una cuenta asociada a este numero de documento");
        }
        this.userId = newUserId;
    }

    public boolean hasAccount() {
        return userId != null;
    }

    public boolean isLinkedTo(Long otherUserId) {
        return Objects.equals(userId, otherUserId);
    }

    public static String normalizeDocument(String documentNumber) {
        String value = documentNumber == null ? "" : documentNumber.trim();
        if (value.isEmpty()) {
            throw new BusinessRuleException("El numero de documento es obligatorio");
        }
        if (value.length() > MAX_DOCUMENT_LENGTH) {
            throw new BusinessRuleException("El numero de documento no debe exceder 20 caracteres");
        }
        if (!value.matches("\\d+")) {
            throw new BusinessRuleException("El numero de documento solo admite caracteres numericos");
        }
        return value;
    }

    private static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String value = phone.trim();
        if (value.length() > MAX_PHONE_LENGTH) {
            throw new BusinessRuleException("El telefono no debe exceder 20 caracteres");
        }
        return value;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
