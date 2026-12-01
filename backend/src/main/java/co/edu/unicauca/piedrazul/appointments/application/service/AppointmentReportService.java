package co.edu.unicauca.piedrazul.appointments.application.service;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentReportUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.MonthlyAppointmentsReport;
import co.edu.unicauca.piedrazul.appointments.application.port.in.ProfessionalMonthlyAppointments;
import co.edu.unicauca.piedrazul.appointments.application.port.out.AppointmentRepositoryPort;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reporte estadistico: cantidad de citas por mes y por medico/terapista en un anio.
 * Las citas canceladas no cuentan, porque su horario queda libre para otro paciente.
 */
@Service
public class AppointmentReportService implements AppointmentReportUseCase {

    private static final int MONTHS = 12;

    private final AppointmentRepositoryPort repository;
    private final ProfessionalQueryUseCase professionalQuery;

    public AppointmentReportService(AppointmentRepositoryPort repository,
                                    ProfessionalQueryUseCase professionalQuery) {
        this.repository = repository;
        this.professionalQuery = professionalQuery;
    }

    @Override
    public MonthlyAppointmentsReport getMonthlyReport(Integer year) {
        if (year == null || year < MIN_YEAR || year > MAX_YEAR) {
            throw new BusinessRuleException(
                    "El anio del reporte debe estar entre " + MIN_YEAR + " y " + MAX_YEAR + ".");
        }

        // professionalId -> 12 contadores (enero = indice 0)
        Map<Long, int[]> countsByProfessional = new LinkedHashMap<>();
        repository.findByDateBetween(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31)).stream()
                .filter(appointment -> !appointment.isCancelled())
                .forEach(appointment -> countsByProfessional
                        .computeIfAbsent(appointment.getProfessionalId(), id -> new int[MONTHS])
                        [appointment.getAppointmentDate().getMonthValue() - 1]++);

        Map<Long, ProfessionalView> professionals = countsByProfessional.isEmpty()
                ? Map.of()
                : professionalQuery.findByIds(countsByProfessional.keySet());

        int[] monthlyTotals = new int[MONTHS];
        List<ProfessionalMonthlyAppointments> rows = new ArrayList<>();

        countsByProfessional.forEach((professionalId, counts) -> {
            ProfessionalView professional = professionals.get(professionalId);
            List<Integer> monthly = new ArrayList<>(MONTHS);
            int total = 0;
            for (int month = 0; month < MONTHS; month++) {
                monthly.add(counts[month]);
                monthlyTotals[month] += counts[month];
                total += counts[month];
            }
            rows.add(new ProfessionalMonthlyAppointments(
                    professionalId,
                    professional != null ? professional.displayName() : "Profesional #" + professionalId,
                    professional != null ? professional.specialtyName() : null,
                    monthly,
                    total));
        });

        rows.sort(Comparator.comparing(ProfessionalMonthlyAppointments::professionalName,
                String.CASE_INSENSITIVE_ORDER));

        return new MonthlyAppointmentsReport(
                year,
                Arrays.stream(monthlyTotals).sum(),
                Arrays.stream(monthlyTotals).boxed().toList(),
                rows);
    }
}
