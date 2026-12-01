package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto;

import java.time.LocalDate;

import co.edu.unicauca.piedrazul.patients.application.port.in.PatientCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PatientRequest(
        @NotBlank(message = "El numero de documento es obligatorio")
        @Size(max = 20, message = "El numero de documento no debe exceder 20 caracteres")
        String documentNumber,

        @Size(max = 20, message = "El telefono no debe exceder 20 caracteres")
        String phone,

        LocalDate birthDate,

        Long userId
) {
    public PatientCommand toCommand() {
        return new PatientCommand(documentNumber, phone, birthDate, userId);
    }
}
