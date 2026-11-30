package co.edu.unicauca.piedrazul.appointments.presentation.dto;

import java.util.List;

/**
 * Citas de un medico/terapista en un anio: una cantidad por cada mes (enero a diciembre).
 */
public record ProfessionalMonthlyAppointments(
        Long professionalId,
        String professionalName,
        String specialtyName,
        List<Integer> monthlyCounts,
        int total
) {
}
