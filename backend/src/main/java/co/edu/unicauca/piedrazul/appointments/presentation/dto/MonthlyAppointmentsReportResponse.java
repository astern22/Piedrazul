package co.edu.unicauca.piedrazul.appointments.presentation.dto;

import java.util.List;

/**
 * Reporte de cantidad de citas por mes y medico para un anio.
 *
 * @param year          anio procesado
 * @param total         total de citas del anio (sin canceladas)
 * @param monthlyTotals total de citas de todos los medicos en cada mes (12 valores)
 * @param professionals un renglon por medico/terapista con citas en el anio
 */
public record MonthlyAppointmentsReportResponse(
        int year,
        int total,
        List<Integer> monthlyTotals,
        List<ProfessionalMonthlyAppointments> professionals
) {
}
