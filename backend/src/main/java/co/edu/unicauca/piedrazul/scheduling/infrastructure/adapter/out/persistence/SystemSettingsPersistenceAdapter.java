package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.scheduling.application.port.out.SystemSettingsRepositoryPort;
import co.edu.unicauca.piedrazul.scheduling.domain.model.BookingWindow;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Adaptador de salida: parametros del sistema en la tabla system_settings (una sola fila). */
@Component
public class SystemSettingsPersistenceAdapter implements SystemSettingsRepositoryPort {

    private final SystemSettingsJpaRepository repository;

    public SystemSettingsPersistenceAdapter(SystemSettingsJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<BookingWindow> findBookingWindow() {
        return repository.findFirstByOrderByIdAsc()
                .map(SystemSettingsEntity::getBookingWindowWeeks)
                .map(BookingWindow::of);
    }

    @Override
    public BookingWindow saveBookingWindow(BookingWindow window) {
        SystemSettingsEntity settings = repository.findFirstByOrderByIdAsc()
                .orElseGet(SystemSettingsEntity::new);
        settings.setBookingWindowWeeks(window.weeks());
        return BookingWindow.of(repository.save(settings).getBookingWindowWeeks());
    }
}
