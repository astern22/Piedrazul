package co.edu.unicauca.piedrazul.users.application.port.in;

import co.edu.unicauca.piedrazul.users.domain.model.User;

import java.util.List;

/** Gestion de cuentas de agendadores (solo administrador). */
public interface SchedulerAccountUseCase {

    User createScheduler(String fullName, String username, String email, String password);

    List<User> findSchedulers();
}
