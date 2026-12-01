package co.edu.unicauca.piedrazul.scheduling.presentation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CancellationPolicyRequest(
        @NotNull(message = "El plazo minimo de cancelacion es obligatorio")
        @Min(value = 1, message = "El plazo minimo de cancelacion debe ser de al menos 1 hora")
        @Max(value = 720, message = "El plazo minimo de cancelacion no puede superar 720 horas")
        Integer minNoticeHours
) {
}
