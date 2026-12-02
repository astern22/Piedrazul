package co.edu.unicauca.piedrazul.appointments.presentation.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Fila del listado de citas para el personal (agendador, medico, administrador):
 * incluye los datos del paciente y del profesional ya resueltos para mostrarlos o exportarlos.
 */
public record AppointmentListItemResponse(
        Long id,
        Long patientId,
        String patientName,
        String documentNumber,
        String patientPhone,
        Long professionalId,
        String professionalName,
        String specialtyName,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,
        String status,
        String cancellationReason
) {
}
