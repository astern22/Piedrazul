package co.edu.unicauca.piedrazul.appointments.presentation;

import co.edu.unicauca.piedrazul.appointments.application.AppointmentReportService;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.MonthlyAppointmentsReportResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Reportes estadisticos de citas. Acceso solo para medicos/terapistas (PROFESSIONAL) y
 * administradores (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/reports/appointments")
public class AppointmentReportController {

    private final AppointmentReportService service;

    public AppointmentReportController(AppointmentReportService service) {
        this.service = service;
    }

    /**
     * Cantidad de citas por mes y medico en el anio indicado (por defecto, el anio actual).
     */
    @GetMapping("/monthly")
    public ResponseEntity<MonthlyAppointmentsReportResponse> monthly(
            @RequestParam(required = false) Integer year) {

        int targetYear = year != null ? year : LocalDate.now().getYear();

        return ResponseEntity.ok(service.getMonthlyReport(targetYear));
    }
}
