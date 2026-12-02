package co.edu.unicauca.piedrazul.appointments.domain;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Politica de cancelacion para pacientes (CR-01): cuantas horas antes del inicio de la cita
 * se puede cancelar. La define el administrador; la regla ya no esta quemada en el codigo.
 */
public record CancellationPolicy(int minNoticeHours) {

    public static final int DEFAULT_NOTICE_HOURS = 48;
    public static final int MIN_NOTICE_HOURS = 1;
    /** Hasta 30 dias. */
    public static final int MAX_NOTICE_HOURS = 720;

    public CancellationPolicy {
        if (minNoticeHours < MIN_NOTICE_HOURS || minNoticeHours > MAX_NOTICE_HOURS) {
            throw new IllegalArgumentException("El plazo minimo de cancelacion debe estar entre "
                    + MIN_NOTICE_HOURS + " y " + MAX_NOTICE_HOURS + " horas.");
        }
    }

    public static CancellationPolicy ofHours(Integer hours) {
        if (hours == null) {
            throw new IllegalArgumentException("El plazo minimo de cancelacion es obligatorio.");
        }
        return new CancellationPolicy(hours);
    }

    public static CancellationPolicy defaultPolicy() {
        return new CancellationPolicy(DEFAULT_NOTICE_HOURS);
    }

    /** Faltan al menos {@code minNoticeHours} horas entre {@code now} y el inicio de la cita. */
    public boolean allows(LocalDateTime appointmentStart, LocalDateTime now) {
        return !now.plusHours(minNoticeHours).isAfter(appointmentStart);
    }

    /** @throws IllegalArgumentException con el plazo vigente si ya no se puede cancelar */
    public void ensureAllows(LocalDateTime appointmentStart, LocalDateTime now) {
        if (!allows(appointmentStart, now)) {
            long hoursLeft = Math.max(0, Duration.between(now, appointmentStart).toHours());
            throw new IllegalArgumentException("Solo puedes cancelar una cita con al menos " + minNoticeHours
                    + " horas de anticipación (plazo vigente). A tu cita le faltan " + hoursLeft + " horas.");
        }
    }
}
