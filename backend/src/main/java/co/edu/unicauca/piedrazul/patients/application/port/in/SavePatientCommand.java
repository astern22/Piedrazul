package co.edu.unicauca.piedrazul.patients.application.port.in;

import java.time.LocalDate;

public record SavePatientCommand(
        String documentNumber,
        String phone,
        LocalDate birthDate,
        Long userId
) {
}
