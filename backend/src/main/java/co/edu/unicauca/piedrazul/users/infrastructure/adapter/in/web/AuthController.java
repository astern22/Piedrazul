package co.edu.unicauca.piedrazul.users.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.users.application.port.in.RegisterPatientAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.in.RegisterPatientAccountUseCase;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import co.edu.unicauca.piedrazul.users.infrastructure.adapter.in.web.dto.RegisterRequest;
import co.edu.unicauca.piedrazul.users.infrastructure.adapter.in.web.dto.RegisterResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints publicos. El inicio de sesion no esta aqui: lo gestiona Keycloak
 * (el frontend redirige al login de Keycloak y recibe un JWT).
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final RegisterPatientAccountUseCase registerPatientAccount;

    public AuthController(RegisterPatientAccountUseCase registerPatientAccount) {
        this.registerPatientAccount = registerPatientAccount;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = registerPatientAccount.register(new RegisterPatientAccountCommand(
                request.username(),
                request.password(),
                request.fullName(),
                request.email(),
                request.documentNumber()));

        return ResponseEntity.ok(new RegisterResponse(user.getUsername()));
    }
}
