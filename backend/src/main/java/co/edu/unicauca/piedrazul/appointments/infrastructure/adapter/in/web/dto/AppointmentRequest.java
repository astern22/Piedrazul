package co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos para agendar o reprogramar una cita. Si quien agenda es un paciente, el
 * {@code patientId} se ignora y se toma del token.
 */
public record AppointmentRequest(
        Long patientId,

        @NotNull(message = "El profesional es obligatorio")
        Long professionalId,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate appointmentDate,

        @NotNull(message = "La hora de inicio es obligatoria")
        LocalTime startTime,

        @NotNull(message = "La hora de finalizacion es obligatoria")
        LocalTime endTime
) {
}
