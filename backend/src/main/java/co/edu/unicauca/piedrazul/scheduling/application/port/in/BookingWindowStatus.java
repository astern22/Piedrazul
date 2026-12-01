package co.edu.unicauca.piedrazul.scheduling.application.port.in;

import java.time.LocalDate;

/** Ventana de agendamiento vigente y la ultima fecha en la que hoy se puede reservar. */
public record BookingWindowStatus(int bookingWindowWeeks, LocalDate lastBookableDate) {
}
