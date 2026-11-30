package co.edu.unicauca.piedrazul.scheduling.presentation.dto;

import java.time.LocalDate;

/**
 * Ventana de agendamiento vigente y la ultima fecha en la que hoy se puede reservar.
 */
public record BookingWindowResponse(
        Integer bookingWindowWeeks,
        LocalDate lastBookableDate
) {
}
