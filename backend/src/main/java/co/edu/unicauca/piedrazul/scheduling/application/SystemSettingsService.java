package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.appointments.domain.CancellationPolicy;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.SystemSettingsEntity;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.SystemSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Parametros globales del agendamiento autonomo configurables por el administrador.
 */
@Service
public class SystemSettingsService {

    public static final int DEFAULT_BOOKING_WINDOW_WEEKS = 4;
    public static final int MIN_BOOKING_WINDOW_WEEKS = 1;
    public static final int MAX_BOOKING_WINDOW_WEEKS = 52;

    private final SystemSettingsRepository repository;

    public SystemSettingsService(SystemSettingsRepository repository) {
        this.repository = repository;
    }

    /**
     * Semanas hacia adelante en las que se habilitan las citas. Si el administrador
     * todavia no ha guardado el parametro se usa el valor por defecto (4 semanas).
     */
    public int getBookingWindowWeeks() {
        return repository.findFirstByOrderByIdAsc()
                .map(SystemSettingsEntity::getBookingWindowWeeks)
                .orElse(DEFAULT_BOOKING_WINDOW_WEEKS);
    }

    @Transactional
    public int updateBookingWindowWeeks(Integer weeks) {
        if (weeks == null
                || weeks < MIN_BOOKING_WINDOW_WEEKS
                || weeks > MAX_BOOKING_WINDOW_WEEKS) {
            throw new IllegalArgumentException(
                    "La ventana de agendamiento debe ser un numero entero de semanas entre "
                            + MIN_BOOKING_WINDOW_WEEKS + " y " + MAX_BOOKING_WINDOW_WEEKS
            );
        }

        SystemSettingsEntity settings = repository.findFirstByOrderByIdAsc()
                .orElseGet(SystemSettingsEntity::new);
        settings.setBookingWindowWeeks(weeks);

        return repository.save(settings).getBookingWindowWeeks();
    }

    /**
     * CR-01: politica de cancelacion vigente. Se lee en cada cancelacion, por eso un cambio del
     * administrador aplica de inmediato sin volver a desplegar. Por defecto, 48 horas.
     */
    public CancellationPolicy getCancellationPolicy() {
        return repository.findFirstByOrderByIdAsc()
                .map(SystemSettingsEntity::getCancellationNoticeHours)
                .map(CancellationPolicy::ofHours)
                .orElseGet(CancellationPolicy::defaultPolicy);
    }

    /** CR-01: el administrador cambia cuantas horas antes se puede cancelar. */
    @Transactional
    public CancellationPolicy updateCancellationNoticeHours(Integer hours) {
        CancellationPolicy policy = CancellationPolicy.ofHours(hours);

        SystemSettingsEntity settings = repository.findFirstByOrderByIdAsc()
                .orElseGet(() -> {
                    SystemSettingsEntity created = new SystemSettingsEntity();
                    created.setBookingWindowWeeks(DEFAULT_BOOKING_WINDOW_WEEKS);
                    return created;
                });
        settings.setCancellationNoticeHours(policy.minNoticeHours());

        return CancellationPolicy.ofHours(repository.save(settings).getCancellationNoticeHours());
    }
}
