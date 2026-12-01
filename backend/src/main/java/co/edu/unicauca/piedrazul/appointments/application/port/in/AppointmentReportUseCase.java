package co.edu.unicauca.piedrazul.appointments.application.port.in;

/** Reporte estadistico de citas por mes y profesional. */
public interface AppointmentReportUseCase {

    int MIN_YEAR = 2000;
    int MAX_YEAR = 2100;

    MonthlyAppointmentsReport getMonthlyReport(Integer year);
}
