package co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentReportUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.MonthlyAppointmentsReport;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Reportes estadisticos de citas (RF7). Acceso solo para medicos/terapistas (PROFESSIONAL)
 * y administradores (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/reports/appointments")
public class AppointmentReportController {

    private final AppointmentReportUseCase appointmentReport;
    private final Clock clock;

    public AppointmentReportController(AppointmentReportUseCase appointmentReport, Clock clock) {
        this.appointmentReport = appointmentReport;
        this.clock = clock;
    }

    /** Cantidad de citas por mes y medico en el anio indicado (por defecto, el anio actual). */
    @GetMapping("/monthly")
    public ResponseEntity<MonthlyAppointmentsReport> monthly(@RequestParam(required = false) Integer year) {
        int targetYear = year != null ? year : LocalDate.now(clock).getYear();
        return ResponseEntity.ok(appointmentReport.getMonthlyReport(targetYear));
    }
}
