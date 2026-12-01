package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ProfessionalRequest(
        @NotNull
        Long userId,

        @NotNull
        Long specialtyId,

        @NotNull
        @Min(5)
        @Max(480)
        Integer appointmentIntervalMinutes
) {
}
