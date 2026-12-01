package co.edu.unicauca.piedrazul.appointments.domain.model;

/** Estado de una cita. */
public enum AppointmentStatus {
    SCHEDULED,
    CANCELLED;

    /**
     * Interpreta el valor guardado en la base de datos. Acepta las variantes historicas de
     * "cancelada" (CANCELED, CANCELADA) que existen en datos anteriores.
     */
    public static AppointmentStatus from(String raw) {
        if (raw == null) {
            return SCHEDULED;
        }
        return switch (raw.trim().toUpperCase()) {
            case "CANCELLED", "CANCELED", "CANCELADA" -> CANCELLED;
            default -> SCHEDULED;
        };
    }
}
