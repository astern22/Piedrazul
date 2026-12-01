package co.edu.unicauca.piedrazul.professionals.application.port.in;

public record RegisterProfessionalCommand(
        String fullName,
        String username,
        String email,
        String password,
        Long specialtyId,
        Integer appointmentIntervalMinutes
) {
}
