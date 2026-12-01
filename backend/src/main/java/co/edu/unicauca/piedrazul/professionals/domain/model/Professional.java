package co.edu.unicauca.piedrazul.professionals.domain.model;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;

/** Medico o terapista de Piedrazul. */
public class Professional {

    public static final int MIN_INTERVAL_MINUTES = 5;
    public static final int MAX_INTERVAL_MINUTES = 480;

    private Long id;
    private final Long userId;
    private final Long specialtyId;
    private Integer appointmentIntervalMinutes;
    private boolean active;

    public Professional(Long id, Long userId, Long specialtyId,
                        Integer appointmentIntervalMinutes, boolean active) {
        this.id = id;
        this.userId = userId;
        this.specialtyId = specialtyId;
        this.appointmentIntervalMinutes = appointmentIntervalMinutes;
        this.active = active;
    }

    /** Alta de un profesional activo. */
    public static Professional create(Long userId, Long specialtyId, Integer appointmentIntervalMinutes) {
        if (userId == null) {
            throw new BusinessRuleException("El usuario del profesional es obligatorio");
        }
        if (specialtyId == null) {
            throw new BusinessRuleException("La especialidad es obligatoria");
        }
        validateInterval(appointmentIntervalMinutes);
        return new Professional(null, userId, specialtyId, appointmentIntervalMinutes, true);
    }

    /**
     * Cambia la duracion de las citas. Las citas ya agendadas conservan su horario; solo se
     * recalculan las franjas libres futuras.
     */
    public void changeAppointmentInterval(Integer minutes) {
        validateInterval(minutes);
        if (!active) {
            throw new BusinessRuleException(
                    "El profesional no se encuentra activo. No se puede modificar su configuracion.");
        }
        this.appointmentIntervalMinutes = minutes;
    }

    /** Duracion de la cita en minutos (0 si no esta configurada). */
    public int intervalMinutesOrZero() {
        return appointmentIntervalMinutes == null ? 0 : appointmentIntervalMinutes;
    }

    public static void validateInterval(Integer minutes) {
        if (minutes == null || minutes < MIN_INTERVAL_MINUTES || minutes > MAX_INTERVAL_MINUTES) {
            throw new BusinessRuleException(
                    "La duracion de la cita debe estar entre " + MIN_INTERVAL_MINUTES + " y "
                            + MAX_INTERVAL_MINUTES + " minutos");
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getSpecialtyId() {
        return specialtyId;
    }

    public Integer getAppointmentIntervalMinutes() {
        return appointmentIntervalMinutes;
    }

    public boolean isActive() {
        return active;
    }
}
