package co.edu.unicauca.piedrazul.scheduling.application.port.in;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Reglas que debe cumplir una cita antes de guardarse: profesional activo, fecha dentro de
 * la ventana, hora que no ha pasado y franja que existe en la disponibilidad semanal.
 */
public interface ValidateBookingUseCase {

    /** @throws co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException si no se puede agendar */
    void validateBookable(Long professionalId, LocalDate date, LocalTime startTime, LocalTime endTime);
}
