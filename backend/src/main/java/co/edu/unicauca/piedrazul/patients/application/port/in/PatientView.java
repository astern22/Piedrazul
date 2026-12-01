package co.edu.unicauca.piedrazul.patients.application.port.in;

import java.time.LocalDate;

/** Paciente con los datos de su cuenta (nombre y correo) ya resueltos. */
public record PatientView(
        Long id,
        Long userId,
        String documentNumber,
        String phone,
        LocalDate birthDate,
        String fullName,
        String email
) {
}
