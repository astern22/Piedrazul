package co.edu.unicauca.piedrazul.patients.infrastructure.web;

import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.common.infrastructure.security.AuthenticatedUserService;
import co.edu.unicauca.piedrazul.common.infrastructure.web.GlobalExceptionHandler;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientManagementUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientQueryUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;
import co.edu.unicauca.piedrazul.patients.application.port.in.SavePatientCommand;
import co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.PatientController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PatientControllerTest {

    @Mock
    private PatientManagementUseCase patientManagement;

    @Mock
    private PatientQueryUseCase patientQuery;

    @Mock
    private AuthenticatedUserService authenticatedUser;

    private MockMvc mockMvc;

    private final PatientView view = new PatientView(1L, 5L, "1061000", "300", null, "Ana Perez", "ana@mail.com");

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PatientController(patientManagement, patientQuery, authenticatedUser))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void create_ReturnsCreated() throws Exception {
        when(patientManagement.create(any(SavePatientCommand.class))).thenReturn(view);

        mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"documentNumber\":\"1061000\",\"phone\":\"300\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Ana Perez"));
    }

    @Test
    void create_NonNumericDocument_ReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"documentNumber\":\"10A61\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(patientManagement);
    }

    @Test
    void findAll() throws Exception {
        when(patientQuery.findAll()).thenReturn(List.of(view));

        mockMvc.perform(get("/api/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentNumber").value("1061000"));
    }

    @Test
    void me_UsesTheSessionIdentity() throws Exception {
        when(authenticatedUser.findKeycloakUserId()).thenReturn(Optional.of("kc-5"));
        when(authenticatedUser.getUsername()).thenReturn("ana");
        when(patientQuery.findForAuthenticatedUser("kc-5", "ana")).thenReturn(view);

        mockMvc.perform(get("/api/patients/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void findById_NotFound_Returns404() throws Exception {
        when(patientQuery.findById(9L)).thenThrow(new NotFoundException("Paciente no encontrado con ID: 9"));

        mockMvc.perform(get("/api/patients/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Paciente no encontrado con ID: 9"));
    }

    @Test
    void delete_ReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/patients/1"))
                .andExpect(status().isNoContent());

        verify(patientManagement).delete(1L);
    }
}
