package co.edu.unicauca.piedrazul.users.application.port.in;

import co.edu.unicauca.piedrazul.users.domain.model.User;

/** Auto-registro publico de pacientes (cuenta + ficha de paciente). */
public interface RegisterPatientAccountUseCase {

    User register(RegisterPatientAccountCommand command);
}
