package co.edu.unicauca.piedrazul.scheduling.application.service;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.ValidateBookingUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingSettingsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.out.WeeklyAvailabilityRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;
import co.edu.unicauca.piedrazul.scheduling.domain.service.SlotGrid;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Reglas de negocio que debe cumplir una cita antes de guardarse (agendamiento autonomo).
 * No depende del modulo de citas, asi se evitan dependencias circulares con el calculo de
 * franjas libres.
 */
@Service
public class BookingRulesService implements ValidateBookingUseCase {

    private final ProfessionalQueryUseCase professionalQuery;
    private final WeeklyAvailabilityRepositoryPort availabilityRepository;
    private final BookingSettingsUseCase bookingSettings;
    private final Clock clock;

    public BookingRulesService(ProfessionalQueryUseCase professionalQuery,
                               WeeklyAvailabilityRepositoryPort availabilityRepository,
                               BookingSettingsUseCase bookingSettings,
                               Clock clock) {
        this.professionalQuery = professionalQuery;
        this.availabilityRepository = availabilityRepository;
        this.bookingSettings = bookingSettings;
        this.clock = clock;
    }

    @Override
    public void validateBookable(Long professionalId, LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (professionalId == null || date == null || startTime == null || endTime == null) {
            throw new BusinessRuleException("El profesional, la fecha y la franja son obligatorios.");
        }

        ProfessionalView professional = professionalQuery.findOptionalById(professionalId)
                .orElseThrow(() -> new BusinessRuleException("El profesional seleccionado no existe."));

        if (!professional.isActive()) {
            throw new BusinessRuleException("El profesional seleccionado no se encuentra activo.");
        }

        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            throw new BusinessRuleException("No se puede agendar una cita en una fecha anterior a hoy.");
        }

        BookingWindow window = bookingSettings.currentWindow();
        if (date.isAfter(window.lastBookableDate(today))) {
            throw new BusinessRuleException(
                    "Solo se pueden agendar citas con hasta " + window.describe() + " de anticipacion.");
        }

        if (date.equals(today) && !startTime.isAfter(LocalTime.now(clock))) {
            throw new BusinessRuleException("No se puede agendar una cita en una hora que ya paso.");
        }

        boolean validSlot = SlotGrid.buildSlots(
                        availabilityRepository.findActiveByProfessionalAndDay(
                                professionalId, date.getDayOfWeek().getValue()),
                        professional.intervalMinutesOrZero())
                .stream()
                .anyMatch(slot -> slot.matches(startTime, endTime));

        if (!validSlot) {
            throw new BusinessRuleException(
                    "El horario seleccionado no corresponde a una franja disponible del profesional.");
        }
    }
}
