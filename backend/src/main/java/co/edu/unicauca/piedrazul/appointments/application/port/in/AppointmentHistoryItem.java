package co.edu.unicauca.piedrazul.appointments.application.port.in;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentHistoryItem(
        Long id,
        Long patientId,
        Long professionalId,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,
        String professionalName,
        String specialtyName,
        String status
) {
}
