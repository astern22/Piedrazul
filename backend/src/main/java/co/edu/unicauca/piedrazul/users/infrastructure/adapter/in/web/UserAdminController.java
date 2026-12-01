package co.edu.unicauca.piedrazul.users.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.users.application.port.in.SchedulerAccountUseCase;
import co.edu.unicauca.piedrazul.users.infrastructure.adapter.in.web.dto.SchedulerRegistrationRequest;
import co.edu.unicauca.piedrazul.users.infrastructure.adapter.in.web.dto.UserSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administracion de cuentas internas. Todo /api/users/** exige rol ADMIN.
 */
@RestController
@RequestMapping("/api/users")
public class UserAdminController {

    private final SchedulerAccountUseCase schedulerAccounts;

    public UserAdminController(SchedulerAccountUseCase schedulerAccounts) {
        this.schedulerAccounts = schedulerAccounts;
    }

    @PostMapping("/schedulers")
    public ResponseEntity<UserSummaryResponse> createScheduler(
            @Valid @RequestBody SchedulerRegistrationRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(UserSummaryResponse.from(schedulerAccounts.createScheduler(
                        request.fullName(), request.username(), request.email(), request.password())));
    }

    @GetMapping("/schedulers")
    public ResponseEntity<List<UserSummaryResponse>> findSchedulers() {
        return ResponseEntity.ok(
                schedulerAccounts.findSchedulers()
                        .stream()
                        .map(UserSummaryResponse::from)
                        .toList());
    }
}
