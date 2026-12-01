package co.edu.unicauca.piedrazul.scheduling.domain.model;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;

import java.time.LocalDate;

/**
 * Ventana de agendamiento: cuantas semanas hacia adelante se habilitan las citas
 * (objeto valor, inmutable).
 */
public record BookingWindow(int weeks) {

    public static final int DEFAULT_WEEKS = 4;
    public static final int MIN_WEEKS = 1;
    public static final int MAX_WEEKS = 52;

    public BookingWindow {
        if (weeks < MIN_WEEKS || weeks > MAX_WEEKS) {
            throw new BusinessRuleException(
                    "La ventana de agendamiento debe ser un numero entero de semanas entre "
                            + MIN_WEEKS + " y " + MAX_WEEKS);
        }
    }

    public static BookingWindow of(Integer weeks) {
        if (weeks == null) {
            throw new BusinessRuleException("La ventana de agendamiento es obligatoria");
        }
        return new BookingWindow(weeks);
    }

    public static BookingWindow defaultWindow() {
        return new BookingWindow(DEFAULT_WEEKS);
    }

    public LocalDate lastBookableDate(LocalDate today) {
        return today.plusWeeks(weeks);
    }

    /** La fecha esta entre hoy y el ultimo dia de la ventana (ambos incluidos). */
    public boolean contains(LocalDate date, LocalDate today) {
        return !date.isBefore(today) && !date.isAfter(lastBookableDate(today));
    }

    public String describe() {
        return weeks + (weeks == 1 ? " semana" : " semanas");
    }
}
