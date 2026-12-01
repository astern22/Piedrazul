package co.edu.unicauca.piedrazul.scheduling.application.port.out;

import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;

import java.util.Optional;

/** Puerto de salida: parametros globales del agendamiento. */
public interface SystemSettingsRepositoryPort {

    Optional<BookingWindow> findBookingWindow();

    BookingWindow saveBookingWindow(BookingWindow window);
}
