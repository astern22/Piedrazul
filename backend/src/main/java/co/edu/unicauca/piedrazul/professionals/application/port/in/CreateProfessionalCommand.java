package co.edu.unicauca.piedrazul.professionals.application.port.in;

public record CreateProfessionalCommand(
        Long userId,
        Long specialtyId,
        Integer appointmentIntervalMinutes
) {
}
