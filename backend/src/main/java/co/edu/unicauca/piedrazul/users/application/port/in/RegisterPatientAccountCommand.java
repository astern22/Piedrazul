package co.edu.unicauca.piedrazul.users.application.port.in;

public record RegisterPatientAccountCommand(
        String username,
        String password,
        String fullName,
        String email,
        String documentNumber
) {
}
