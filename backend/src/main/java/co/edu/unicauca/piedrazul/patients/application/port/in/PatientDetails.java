package co.edu.unicauca.piedrazul.patients.application.port.in;

import java.time.LocalDate;

/**
 * Modelo de lectura que exponen los casos de uso: el paciente junto con el
 * nombre y correo de la cuenta de usuario vinculada (si la tiene).
 */
public record PatientDetails(
        Long id,
        Long userId,
        String documentNumber,
        String phone,
        LocalDate birthDate,
        String fullName,
        String email
) {
}
