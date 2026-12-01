package co.edu.unicauca.piedrazul.scheduling.domain.model;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;

import java.time.LocalTime;

/** Horario de atencion de un profesional en un dia de la semana (1 = lunes ... 7 = domingo). */
public class WeeklyAvailability {

    private Long id;
    private final Long professionalId;
    private final Integer dayOfWeek;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private boolean active;

    public WeeklyAvailability(Long id, Long professionalId, Integer dayOfWeek,
                              LocalTime startTime, LocalTime endTime, boolean active) {
        this.id = id;
        this.professionalId = professionalId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.active = active;
    }

    public static WeeklyAvailability create(Long professionalId, Integer dayOfWeek,
                                            LocalTime startTime, LocalTime endTime) {
        if (professionalId == null) {
            throw new BusinessRuleException("El profesional es obligatorio");
        }
        if (dayOfWeek == null || dayOfWeek < 1 || dayOfWeek > 7) {
            throw new BusinessRuleException("El dia de la semana debe estar entre 1 (lunes) y 7 (domingo)");
        }
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new BusinessRuleException("La hora de inicio debe ser anterior a la hora de finalizacion");
        }
        return new WeeklyAvailability(null, professionalId, dayOfWeek, startTime, endTime, true);
    }

    /** Los rangos contiguos (08:00-12:00 y 12:00-14:00) no se cruzan. */
    public boolean overlaps(LocalTime otherStart, LocalTime otherEnd) {
        return startTime.isBefore(otherEnd) && endTime.isAfter(otherStart);
    }

    public void deactivate() {
        this.active = false;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProfessionalId() {
        return professionalId;
    }

    public Integer getDayOfWeek() {
        return dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public boolean isActive() {
        return active;
    }
}
