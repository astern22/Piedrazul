package co.edu.unicauca.piedrazul.appointments.application;

import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentEntity;
import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentRepository;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.MonthlyAppointmentsReportResponse;
import co.edu.unicauca.piedrazul.appointments.presentation.dto.ProfessionalMonthlyAppointments;
import co.edu.unicauca.piedrazul.professionals.application.ProfessionalService;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Reporte estadistico: cantidad de citas por mes y por medico/terapista en un anio.
 * <p>
 * Las citas canceladas no cuentan, porque su horario queda libre para otro paciente.
 */
@Service
public class AppointmentReportService {

    public static final int MIN_YEAR = 2000;
    public static final int MAX_YEAR = 2100;
    private static final int MONTHS = 12;

    private final AppointmentRepository repository;
    private final ProfessionalService professionalService;

    public AppointmentReportService(
            AppointmentRepository repository,
            ProfessionalService professionalService) {
        this.repository = repository;
        this.professionalService = professionalService;
    }

    public MonthlyAppointmentsReportResponse getMonthlyReport(Integer year) {
        if (year == null || year < MIN_YEAR || year > MAX_YEAR) {
            throw new IllegalArgumentException(
                    "El anio del reporte debe estar entre " + MIN_YEAR + " y " + MAX_YEAR + ".");
        }

        List<AppointmentEntity> appointments = repository
                .findByAppointmentDateBetween(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
                .stream()
                .filter(appointment -> !isCancelled(appointment))
                .toList();

        // professionalId -> 12 contadores (enero = indice 0)
        Map<Long, int[]> countsByProfessional = new LinkedHashMap<>();
        for (AppointmentEntity appointment : appointments) {
            int[] counts = countsByProfessional.computeIfAbsent(
                    appointment.getProfessionalId(), id -> new int[MONTHS]);
            counts[appointment.getAppointmentDate().getMonthValue() - 1]++;
        }

        Map<Long, ProfessionalEntity> professionals = loadProfessionals(countsByProfessional.keySet());

        Set<Long> userIds = professionals.values().stream()
                .map(ProfessionalEntity::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> specialtyIds = professionals.values().stream()
                .map(ProfessionalEntity::getSpecialtyId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> fullNames = professionals.isEmpty()
                ? Map.of() : professionalService.findFullNamesByUserIds(userIds);
        Map<Long, String> specialtyNames = professionals.isEmpty()
                ? Map.of() : professionalService.findSpecialtyNamesByIds(specialtyIds);

        int[] monthlyTotals = new int[MONTHS];
        List<ProfessionalMonthlyAppointments> rows = new ArrayList<>();

        for (Map.Entry<Long, int[]> entry : countsByProfessional.entrySet()) {
            Long professionalId = entry.getKey();
            int[] counts = entry.getValue();
            ProfessionalEntity professional = professionals.get(professionalId);

            String name = "Profesional #" + professionalId;
            String specialty = null;
            if (professional != null) {
                if (professional.getUserId() != null && fullNames.containsKey(professional.getUserId())) {
                    name = fullNames.get(professional.getUserId());
                }
                if (professional.getSpecialtyId() != null
                        && specialtyNames.containsKey(professional.getSpecialtyId())) {
                    specialty = specialtyNames.get(professional.getSpecialtyId());
                }
            }

            int total = 0;
            List<Integer> monthly = new ArrayList<>(MONTHS);
            for (int month = 0; month < MONTHS; month++) {
                monthly.add(counts[month]);
                monthlyTotals[month] += counts[month];
                total += counts[month];
            }

            rows.add(new ProfessionalMonthlyAppointments(professionalId, name, specialty, monthly, total));
        }

        rows.sort(Comparator.comparing(ProfessionalMonthlyAppointments::professionalName,
                String.CASE_INSENSITIVE_ORDER));

        return new MonthlyAppointmentsReportResponse(
                year,
                Arrays.stream(monthlyTotals).sum(),
                Arrays.stream(monthlyTotals).boxed().toList(),
                rows);
    }

    private Map<Long, ProfessionalEntity> loadProfessionals(Set<Long> professionalIds) {
        Map<Long, ProfessionalEntity> professionals = new HashMap<>();
        for (Long professionalId : professionalIds) {
            try {
                professionals.put(professionalId, professionalService.findById(professionalId));
            } catch (RuntimeException ignored) {
                // Profesional eliminado: aparece como "Profesional #id"
            }
        }
        return professionals;
    }

    private boolean isCancelled(AppointmentEntity appointment) {
        if (appointment == null || appointment.getStatus() == null) {
            return false;
        }
        String status = appointment.getStatus().toUpperCase();
        return "CANCELLED".equals(status) || "CANCELED".equals(status) || "CANCELADA".equals(status);
    }
}
