package co.edu.unicauca.piedrazul.users.application.service;

import co.edu.unicauca.piedrazul.users.application.port.in.AccountProvisioningUseCase;
import co.edu.unicauca.piedrazul.users.application.port.in.NewAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.in.SchedulerAccountUseCase;
import co.edu.unicauca.piedrazul.users.application.port.out.UserRepositoryPort;
import co.edu.unicauca.piedrazul.users.domain.model.RoleName;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SchedulerAccountService implements SchedulerAccountUseCase {

    private final AccountProvisioningUseCase accountProvisioning;
    private final UserRepositoryPort userRepository;

    public SchedulerAccountService(AccountProvisioningUseCase accountProvisioning,
                                   UserRepositoryPort userRepository) {
        this.accountProvisioning = accountProvisioning;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public User createScheduler(String fullName, String username, String email, String password) {
        return accountProvisioning.createAccount(
                new NewAccountCommand(username, email, fullName, password, RoleName.SCHEDULER));
    }

    @Override
    public List<User> findSchedulers() {
        return userRepository.findByRoleOrderByFullName(RoleName.SCHEDULER);
    }
}
