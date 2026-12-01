package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto;

import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;

import java.time.LocalDate;

public record PatientResponse(
        Long id,
        Long userId,
        String documentNumber,
        String phone,
        LocalDate birthDate,
        String fullName,
        String email
) {

    public static PatientResponse from(PatientView view) {
        return new PatientResponse(
                view.id(),
                view.userId(),
                view.documentNumber(),
                view.phone(),
                view.birthDate(),
                view.fullName(),
                view.email());
    }
}
