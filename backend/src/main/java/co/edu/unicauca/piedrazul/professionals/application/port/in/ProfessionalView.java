package co.edu.unicauca.piedrazul.professionals.application.port.in;

/** Profesional con su nombre y especialidad ya resueltos. */
public record ProfessionalView(
        Long id,
        Long userId,
        String fullName,
        Long specialtyId,
        String specialtyName,
        Integer appointmentIntervalMinutes,
        Boolean active
) {

    /** Nombre para mostrar; si la cuenta ya no existe se usa el id. */
    public String displayName() {
        return fullName != null ? fullName : "Profesional #" + id;
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    public int intervalMinutesOrZero() {
        return appointmentIntervalMinutes == null ? 0 : appointmentIntervalMinutes;
    }
}
