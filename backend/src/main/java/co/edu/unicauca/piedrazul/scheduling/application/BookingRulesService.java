package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalEntity;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalRepository;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityEntity;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Reglas de negocio que debe cumplir una cita antes de guardarse (agendamiento autonomo):
 * profesional activo, fecha dentro de la ventana de agendamiento, hora que no ha pasado y
 * franja que realmente existe en la disponibilidad semanal del profesional.
 * <p>
 * Es independiente de {@code AppointmentService} (solo usa repositorios) para evitar
 * dependencias circulares con {@code AvailableSlotService}.
 */
@Service
public class BookingRulesService {

    private final ProfessionalRepository professionalRepository;
    private final WeeklyAvailabilityRepository availabilityRepository;
    private final SystemSettingsService settingsService;

    public BookingRulesService(
            ProfessionalRepository professionalRepository,
            WeeklyAvailabilityRepository availabilityRepository,
            SystemSettingsService settingsService) {

        this.professionalRepository = professionalRepository;
        this.availabilityRepository = availabilityRepository;
        this.settingsService = settingsService;
    }

    /**
     * @throws IllegalArgumentException con un mensaje apto para el usuario si la cita
     *                                  no puede agendarse.
     */
    public void validateBookable(
            Long professionalId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime) {

        ProfessionalEntity professional = professionalRepository.findById(professionalId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El profesional seleccionado no existe."));

        if (!Boolean.TRUE.equals(professional.getActive())) {
            throw new IllegalArgumentException(
                    "El profesional seleccionado no se encuentra activo.");
        }

        LocalDate today = LocalDate.now();
        int windowWeeks = settingsService.getBookingWindowWeeks();

        if (date.isAfter(today.plusWeeks(windowWeeks))) {
            throw new IllegalArgumentException(
                    "Solo se pueden agendar citas con hasta " + windowWeeks
                            + (windowWeeks == 1 ? " semana" : " semanas") + " de anticipacion.");
        }

        if (date.equals(today) && !startTime.isAfter(LocalTime.now())) {
            throw new IllegalArgumentException(
                    "No se puede agendar una cita en una hora que ya paso.");
        }

        List<WeeklyAvailabilityEntity> availabilities =
                availabilityRepository.findByProfessionalIdAndDayOfWeekAndActiveTrue(
                        professionalId,
                        date.getDayOfWeek().getValue()
                );

        int interval = professional.getAppointmentIntervalMinutes() == null
                ? 0
                : professional.getAppointmentIntervalMinutes();

        boolean validSlot = SlotGrid.buildSlots(availabilities, interval)
                .stream()
                .anyMatch(slot -> slot.startTime().equals(startTime)
                        && slot.endTime().equals(endTime));

        if (!validSlot) {
            throw new IllegalArgumentException(
                    "El horario seleccionado no corresponde a una franja disponible del profesional.");
        }
    }
}
