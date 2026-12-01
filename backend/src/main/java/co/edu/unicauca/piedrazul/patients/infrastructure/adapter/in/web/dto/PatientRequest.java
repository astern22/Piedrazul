package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PatientRequest(
        @NotBlank(message = "El numero de documento es obligatorio")
        @Size(max = 20, message = "El numero de documento no debe exceder 20 caracteres")
        @Pattern(regexp = "^\\s*\\d+\\s*$", message = "El numero de documento solo admite numeros")
        String documentNumber,

        @Size(max = 20, message = "El telefono no debe exceder 20 caracteres")
        String phone,

        @PastOrPresent(message = "La fecha de nacimiento no puede ser futura")
        LocalDate birthDate,

        Long userId
) {
}
