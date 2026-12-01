package co.edu.unicauca.piedrazul.users.application.port.in;

import co.edu.unicauca.piedrazul.users.domain.model.RoleName;

public record NewAccountCommand(
        String username,
        String email,
        String fullName,
        String password,
        RoleName role
) {
}
