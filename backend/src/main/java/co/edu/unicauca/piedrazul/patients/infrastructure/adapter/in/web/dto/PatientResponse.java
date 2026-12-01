package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto;

import java.time.LocalDate;

import co.edu.unicauca.piedrazul.patients.application.port.in.PatientDetails;

public record PatientResponse(
        Long id,
        Long userId,
        String documentNumber,
        String phone,
        LocalDate birthDate,
        String fullName,
        String email
) {
    public static PatientResponse from(PatientDetails details) {
        return new PatientResponse(
                details.id(),
                details.userId(),
                details.documentNumber(),
                details.phone(),
                details.birthDate(),
                details.fullName(),
                details.email());
    }
}
