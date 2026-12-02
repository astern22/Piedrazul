package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.common.GlobalExceptionHandler;
import co.edu.unicauca.piedrazul.patients.application.port.in.CreatePatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.DeletePatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.FindPatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.GetCurrentPatientUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientCommand;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientDetails;
import co.edu.unicauca.piedrazul.patients.application.port.in.UpdatePatientUseCase;
import co.edu.unicauca.piedrazul.patients.domain.exception.PatientDomainException;
import co.edu.unicauca.piedrazul.patients.domain.exception.PatientNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PatientControllerTest {

    private static final String PATIENT_JSON = """
            {
                "documentNumber": "12345678",
                "phone": "3001234567",
                "birthDate": "1995-05-20",
                "userId": 2
            }
            """;

    private MockMvc mockMvc;

    @Mock
    private CreatePatientUseCase createPatient;
    @Mock
    private UpdatePatientUseCase updatePatient;
    @Mock
    private DeletePatientUseCase deletePatient;
    @Mock
    private FindPatientUseCase findPatient;
    @Mock
    private GetCurrentPatientUseCase getCurrentPatient;

    private PatientDetails sample;

    @BeforeEach
    void setUp() {
        PatientController controller = new PatientController(
                createPatient, updatePatient, deletePatient, findPatient, getCurrentPatient);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        sample = new PatientDetails(1L, 2L, "12345678", "3001234567",
                LocalDate.of(1995, 5, 20), "Juan Perez", "juan@example.com");
    }

    @Test
    void testCreatePatient() throws Exception {
        when(createPatient.create(any(PatientCommand.class))).thenReturn(sample);

        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(PATIENT_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.documentNumber").value("12345678"))
                .andExpect(jsonPath("$.fullName").value("Juan Perez"));

        verify(createPatient).create(new PatientCommand("12345678", "3001234567", LocalDate.of(1995, 5, 20), 2L));
    }

    @Test
    void testCreatePatient_InvalidBody_Returns400() throws Exception {
        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"documentNumber\": \"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(createPatient);
    }

    @Test
    void testCreatePatient_BusinessRule_Returns400() throws Exception {
        when(createPatient.create(any(PatientCommand.class)))
                .thenThrow(new PatientDomainException("El numero de documento ya esta registrado"));

        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(PATIENT_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El numero de documento ya esta registrado"));
    }

    @Test
    void testFindAll() throws Exception {
        when(findPatient.findAll()).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].documentNumber").value("12345678"));
    }

    @Test
    void testFindByCurrentUser() throws Exception {
        when(getCurrentPatient.getCurrentPatient()).thenReturn(sample);

        mockMvc.perform(get("/api/patients/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.documentNumber").value("12345678"));
    }

    @Test
    void testFindById() throws Exception {
        when(findPatient.findById(1L)).thenReturn(sample);

        mockMvc.perform(get("/api/patients/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.fullName").value("Juan Perez"));
    }

    @Test
    void testFindById_NotFound_Returns404() throws Exception {
        when(findPatient.findById(99L)).thenThrow(new PatientNotFoundException("Paciente no encontrado con ID: 99"));

        mockMvc.perform(get("/api/patients/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Paciente no encontrado con ID: 99"));
    }

    @Test
    void testFindByDocumentNumber() throws Exception {
        when(findPatient.findByDocumentNumber("12345678")).thenReturn(sample);

        mockMvc.perform(get("/api/patients/document/12345678"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.documentNumber").value("12345678"));
    }

    @Test
    void testUpdatePatient() throws Exception {
        when(updatePatient.update(eq(1L), any(PatientCommand.class))).thenReturn(sample);

        mockMvc.perform(put("/api/patients/1").contentType(MediaType.APPLICATION_JSON).content(PATIENT_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.documentNumber").value("12345678"));
    }

    @Test
    void testDeletePatient() throws Exception {
        mockMvc.perform(delete("/api/patients/1"))
                .andExpect(status().isNoContent());

        verify(deletePatient).delete(1L);
    }
}
