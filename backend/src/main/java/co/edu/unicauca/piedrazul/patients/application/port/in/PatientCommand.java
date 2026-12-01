package co.edu.unicauca.piedrazul.patients.application.port.in;

import java.time.LocalDate;

/** Datos de entrada para crear o actualizar un paciente. */
public record PatientCommand(
        String documentNumber,
        String phone,
        LocalDate birthDate,
        Long userId
) {
}
