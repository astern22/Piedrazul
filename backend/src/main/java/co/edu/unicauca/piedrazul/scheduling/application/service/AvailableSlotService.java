package co.edu.unicauca.piedrazul.scheduling.application.service;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentQueryUseCase;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.AvailableSlotsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingSettingsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.out.WeeklyAvailabilityRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.domain.model.TimeSlot;
import co.edu.unicauca.piedrazul.scheduling.domain.service.SlotGrid;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class AvailableSlotService implements AvailableSlotsUseCase {

    private final WeeklyAvailabilityRepositoryPort availabilityRepository;
    private final ProfessionalQueryUseCase professionalQuery;
    private final AppointmentQueryUseCase appointmentQuery;
    private final BookingSettingsUseCase bookingSettings;
    private final Clock clock;

    public AvailableSlotService(WeeklyAvailabilityRepositoryPort availabilityRepository,
                                ProfessionalQueryUseCase professionalQuery,
                                AppointmentQueryUseCase appointmentQuery,
                                BookingSettingsUseCase bookingSettings,
                                Clock clock) {
        this.availabilityRepository = availabilityRepository;
        this.professionalQuery = professionalQuery;
        this.appointmentQuery = appointmentQuery;
        this.bookingSettings = bookingSettings;
        this.clock = clock;
    }

    /**
     * Franjas libres de un profesional en una fecha. Solo se ofrecen fechas desde hoy hasta
     * el final de la ventana de agendamiento, y en el dia de hoy unicamente las franjas que
     * aun no han empezado.
     */
    @Override
    public List<TimeSlot> getAvailableSlots(Long professionalId, LocalDate date) {
        ProfessionalView professional = professionalQuery.findOptionalById(professionalId)
                .orElseThrow(() -> new NotFoundException("Profesional no encontrado"));

        if (!professional.isActive()) {
            throw new BusinessRuleException("El profesional no esta activo");
        }

        LocalDate today = LocalDate.now(clock);
        if (date == null || !bookingSettings.currentWindow().contains(date, today)) {
            return List.of();
        }

        List<Appointment> booked = appointmentQuery.findActiveByProfessionalAndDate(professionalId, date);
        boolean isToday = date.equals(today);
        LocalTime now = LocalTime.now(clock);

        return SlotGrid.buildSlots(
                        availabilityRepository.findActiveByProfessionalAndDay(
                                professionalId, date.getDayOfWeek().getValue()),
                        professional.intervalMinutesOrZero())
                .stream()
                .filter(slot -> !isToday || slot.startTime().isAfter(now))
                .filter(slot -> booked.stream()
                        .noneMatch(appointment -> slot.overlaps(appointment.getStartTime(), appointment.getEndTime())))
                .toList();
    }
}
