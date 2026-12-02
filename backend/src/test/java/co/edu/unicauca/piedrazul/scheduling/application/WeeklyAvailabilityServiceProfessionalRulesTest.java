package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalEntity;
import co.edu.unicauca.piedrazul.professionals.infrastructure.persistence.ProfessionalRepository;
import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityRepository;
import co.edu.unicauca.piedrazul.scheduling.presentation.dto.WeeklyAvailabilityRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * E3-HU01-CA04: no se puede configurar la disponibilidad de un profesional inactivo
 * o inexistente.
 */
@ExtendWith(MockitoExtension.class)
class WeeklyAvailabilityServiceProfessionalRulesTest {

    @Mock
    private WeeklyAvailabilityRepository repository;

    @Mock
    private ProfessionalRepository professionalRepository;

    @InjectMocks
    private WeeklyAvailabilityService service;

    private WeeklyAvailabilityRequest request() {
        return new WeeklyAvailabilityRequest(10L, 1, LocalTime.of(8, 0), LocalTime.of(12, 0));
    }

    @Test
    void testCreate_InactiveProfessional_IsRejected() {
        ProfessionalEntity inactive = new ProfessionalEntity();
        inactive.setId(10L);
        inactive.setActive(false);
        when(professionalRepository.findById(10L)).thenReturn(Optional.of(inactive));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.create(request()));

        assertEquals(
                "El profesional no se encuentra activo. No se puede configurar su disponibilidad.",
                ex.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void testCreate_UnknownProfessional_IsRejected() {
        when(professionalRepository.findById(10L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.create(request()));

        assertEquals("Profesional no encontrado", ex.getMessage());
        verify(repository, never()).save(any());
    }
}
