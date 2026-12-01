package co.edu.unicauca.piedrazul.appointments.application.port.in;

import java.time.LocalDate;
import java.time.LocalTime;

/** Datos para agendar o reprogramar una cita. */
public record AppointmentCommand(
        Long patientId,
        Long professionalId,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime
) {
}
