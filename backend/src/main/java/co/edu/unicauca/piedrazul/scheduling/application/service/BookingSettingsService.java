package co.edu.unicauca.piedrazul.scheduling.application.service;

import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingSettingsUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.BookingWindowStatus;
import co.edu.unicauca.piedrazul.scheduling.application.port.out.SystemSettingsRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class BookingSettingsService implements BookingSettingsUseCase {

    private final SystemSettingsRepositoryPort repository;
    private final Clock clock;

    public BookingSettingsService(SystemSettingsRepositoryPort repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Ventana vigente. Si el administrador todavia no ha guardado el parametro se usa el valor
     * por defecto (4 semanas).
     */
    @Override
    public BookingWindow currentWindow() {
        return repository.findBookingWindow().orElseGet(BookingWindow::defaultWindow);
    }

    @Override
    public BookingWindowStatus getBookingWindow() {
        return toStatus(currentWindow());
    }

    @Override
    @Transactional
    public BookingWindowStatus updateBookingWindow(Integer weeks) {
        return toStatus(repository.saveBookingWindow(BookingWindow.of(weeks)));
    }

    private BookingWindowStatus toStatus(BookingWindow window) {
        return new BookingWindowStatus(window.weeks(), window.lastBookableDate(LocalDate.now(clock)));
    }
}
