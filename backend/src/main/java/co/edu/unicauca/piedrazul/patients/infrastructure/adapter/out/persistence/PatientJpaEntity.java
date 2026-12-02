package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.persistence;

import java.time.LocalDate;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Representacion JPA de la tabla patients. Solo se usa dentro del adaptador de persistencia. */
@Entity
@Table(name = "patients")
public class PatientJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", unique = true)
    private Long userId;

    @NotBlank
    @Size(max = 20)
    @Column(name = "document_number", nullable = false, unique = true, length = 20)
    private String documentNumber;

    @Size(max = 20)
    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    public PatientJpaEntity() {
    }

    public PatientJpaEntity(Long id, Long userId, String documentNumber, String phone, LocalDate birthDate) {
        this.id = id;
        this.userId = userId;
        this.documentNumber = documentNumber;
        this.phone = phone;
        this.birthDate = birthDate;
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

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public void setDocumentNumber(String documentNumber) {
        this.documentNumber = documentNumber;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }
}
