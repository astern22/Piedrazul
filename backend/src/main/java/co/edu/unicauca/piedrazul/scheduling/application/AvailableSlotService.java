package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.appointments.application.AppointmentService;
import co.edu.unicauca.piedrazul.appointments.infrastructure.persistence.AppointmentEntity;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalEntity;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalRepository;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityEntity;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityRepository;
import co.edu.unicauca.piedrazul.scheduling.presentation.dto.AvailableSlotResponse;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class AvailableSlotService {

    private final WeeklyAvailabilityRepository availabilityRepository;
    private final ProfessionalRepository professionalRepository;
    private final AppointmentService appointmentService;
    private final SystemSettingsService settingsService;

    public AvailableSlotService(
            WeeklyAvailabilityRepository availabilityRepository,
            ProfessionalRepository professionalRepository,
            AppointmentService appointmentService,
            SystemSettingsService settingsService) {

        this.availabilityRepository = availabilityRepository;
        this.professionalRepository = professionalRepository;
        this.appointmentService = appointmentService;
        this.settingsService = settingsService;
    }

    /**
     * Franjas libres de un profesional en una fecha. Solo se ofrecen fechas desde hoy
     * hasta el final de la ventana de agendamiento configurada por el administrador,
     * y en el dia de hoy unicamente las franjas que aun no han empezado.
     */
    public List<AvailableSlotResponse> getAvailableSlots(
            Long professionalId,
            LocalDate date) {

        ProfessionalEntity professional =
                professionalRepository.findById(professionalId)
                        .orElseThrow(() ->
                                new RuntimeException("Profesional no encontrado"));

        if (!Boolean.TRUE.equals(professional.getActive())) {
            throw new RuntimeException("El profesional no esta activo");
        }

        LocalDate today = LocalDate.now();
        LocalDate lastBookableDate =
                today.plusWeeks(settingsService.getBookingWindowWeeks());

        if (date.isBefore(today) || date.isAfter(lastBookableDate)) {
            return List.of();
        }

        int dayOfWeek = date.getDayOfWeek().getValue();

        List<WeeklyAvailabilityEntity> availabilities =
                availabilityRepository
                        .findByProfessionalIdAndDayOfWeek(
                                professionalId,
                                dayOfWeek
                        )
                        .stream()
                        .filter(WeeklyAvailabilityEntity::getActive)
                        .toList();

        List<AppointmentEntity> appointments =
                appointmentService.findAppointments(
                        professionalId,
                        date
                );

        int interval =
                professional.getAppointmentIntervalMinutes() == null
                        ? 0
                        : professional.getAppointmentIntervalMinutes();

        boolean isToday = date.equals(today);
        LocalTime now = LocalTime.now();

        return SlotGrid.buildSlots(availabilities, interval)
                .stream()
                .filter(slot -> !isToday || slot.startTime().isAfter(now))
                .filter(slot -> appointments.stream()
                        .noneMatch(appointment ->
                                slot.startTime().isBefore(appointment.getEndTime())
                                        && slot.endTime().isAfter(appointment.getStartTime())))
                .toList();
    }
}
