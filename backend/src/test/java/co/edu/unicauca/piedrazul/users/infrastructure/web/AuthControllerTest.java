package co.edu.unicauca.piedrazul.users.infrastructure.web;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.infrastructure.web.GlobalExceptionHandler;
import co.edu.unicauca.piedrazul.users.application.port.in.RegisterPatientAccountCommand;
import co.edu.unicauca.piedrazul.users.application.port.in.RegisterPatientAccountUseCase;
import co.edu.unicauca.piedrazul.users.domain.model.User;
import co.edu.unicauca.piedrazul.users.infrastructure.adapter.in.web.AuthController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private RegisterPatientAccountUseCase registerPatientAccount;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(registerPatientAccount))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void register_ReturnsUsername() throws Exception {
        when(registerPatientAccount.register(any(RegisterPatientAccountCommand.class)))
                .thenReturn(new User(1L, "ana", "Ana Perez", "ana@mail.com", true, "kc-1", null));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"ana","password":"secreto1","fullName":"Ana Perez",
                                 "email":"ana@mail.com","documentNumber":"1061000"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana"));
    }

    @Test
    void register_InvalidData_ReturnsBadRequestWithoutCallingUseCase() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"ana","password":"123","fullName":"Ana",
                                 "email":"no-es-correo","documentNumber":"10A"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registerPatientAccount);
    }

    @Test
    void register_BusinessError_ReturnsMessage() throws Exception {
        when(registerPatientAccount.register(any(RegisterPatientAccountCommand.class)))
                .thenThrow(new BusinessRuleException("El nombre de usuario ya esta en uso"));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"ana","password":"secreto1","fullName":"Ana Perez",
                                 "email":"ana@mail.com","documentNumber":"1061000"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El nombre de usuario ya esta en uso"));
    }
}
