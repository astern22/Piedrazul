package co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

/** Justificacion de la cancelacion (acepta "reason", "motivo", "cancellationReason" o "justificacion"). */
public record CancelAppointmentRequest(
        @JsonAlias({"motivo", "cancellationReason", "justificacion"})
        String reason
) {
}
