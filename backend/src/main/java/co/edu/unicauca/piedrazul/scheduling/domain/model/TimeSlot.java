package co.edu.unicauca.piedrazul.scheduling.domain.model;

import java.time.LocalTime;

/** Franja horaria [inicio, fin) de un dia. */
public record TimeSlot(LocalTime startTime, LocalTime endTime) {

    /** Dos franjas se cruzan si comparten algun minuto (las contiguas no se cruzan). */
    public boolean overlaps(LocalTime otherStart, LocalTime otherEnd) {
        return startTime.isBefore(otherEnd) && endTime.isAfter(otherStart);
    }

    public boolean matches(LocalTime otherStart, LocalTime otherEnd) {
        return startTime.equals(otherStart) && endTime.equals(otherEnd);
    }
}
