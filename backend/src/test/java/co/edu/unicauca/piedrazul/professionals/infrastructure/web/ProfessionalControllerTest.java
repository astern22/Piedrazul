package co.edu.unicauca.piedrazul.professionals.infrastructure.web;

import co.edu.unicauca.piedrazul.common.infrastructure.web.GlobalExceptionHandler;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalManagementUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import co.edu.unicauca.piedrazul.professionals.application.port.in.RegisterProfessionalCommand;
import co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.ProfessionalController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProfessionalControllerTest {

    @Mock
    private ProfessionalManagementUseCase professionalManagement;

    @Mock
    private ProfessionalQueryUseCase professionalQuery;

    private MockMvc mockMvc;

    private final ProfessionalView view = new ProfessionalView(10L, 5L, "Dra. Laura Gomez", 2L, "Pediatria", 30, true);

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ProfessionalController(professionalManagement, professionalQuery))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void register_ReturnsFullName() throws Exception {
        when(professionalManagement.register(any(RegisterProfessionalCommand.class))).thenReturn(view);

        mockMvc.perform(post("/api/professionals/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Dra. Laura Gomez","username":"medico1","email":"laura@mail.com",
                                 "password":"secreto1","specialtyId":2,"appointmentIntervalMinutes":30}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Dra. Laura Gomez"))
                .andExpect(jsonPath("$.specialtyName").value("Pediatria"));
    }

    @Test
    void findActive() throws Exception {
        when(professionalQuery.findActive()).thenReturn(List.of(view));

        mockMvc.perform(get("/api/professionals/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void updateAppointmentInterval_OutOfRange_ReturnsBadRequest() throws Exception {
        mockMvc.perform(patch("/api/professionals/10/appointment-interval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appointmentIntervalMinutes\": 2}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(professionalManagement);
    }

    @Test
    void updateAppointmentInterval() throws Exception {
        when(professionalManagement.updateAppointmentInterval(10L, 45))
                .thenReturn(new ProfessionalView(10L, 5L, "Dra. Laura Gomez", 2L, "Pediatria", 45, true));

        mockMvc.perform(patch("/api/professionals/10/appointment-interval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appointmentIntervalMinutes\": 45}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointmentIntervalMinutes").value(45));
    }
}
