package co.edu.unicauca.piedrazul.scheduling.application.port.in;

import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;

/** Parametros globales del agendamiento autonomo. */
public interface BookingSettingsUseCase {

    /** Ventana vigente (o la de por defecto si el administrador no la ha configurado). */
    BookingWindow currentWindow();

    BookingWindowStatus getBookingWindow();

    BookingWindowStatus updateBookingWindow(Integer weeks);
}
