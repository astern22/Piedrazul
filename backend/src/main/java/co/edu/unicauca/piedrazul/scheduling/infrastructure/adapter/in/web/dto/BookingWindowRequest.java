package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookingWindowRequest(
        @NotNull(message = "La ventana de agendamiento es obligatoria")
        @Min(value = 1, message = "La ventana de agendamiento debe ser de al menos 1 semana")
        @Max(value = 52, message = "La ventana de agendamiento no puede superar las 52 semanas")
        Integer bookingWindowWeeks
) {
}
