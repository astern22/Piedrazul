package co.edu.unicauca.piedrazul.professionals.application;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.professionals.application.port.out.SpecialtyRepositoryPort;
import co.edu.unicauca.piedrazul.professionals.application.service.SpecialtyService;
import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SpecialtyServiceTest {

    @Mock
    private SpecialtyRepositoryPort repository;

    private SpecialtyService service;

    @BeforeEach
    void setUp() {
        service = new SpecialtyService(repository);
    }

    @Test
    void create_Success() {
        when(repository.existsByNameIgnoreCase("Pediatria")).thenReturn(false);
        when(repository.save(any(Specialty.class))).thenReturn(new Specialty(1L, "Pediatria"));

        Specialty created = service.create(" Pediatria ");

        assertEquals(1L, created.getId());
    }

    @Test
    void create_AlreadyExists_IsRejected() {
        when(repository.existsByNameIgnoreCase("Pediatria")).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.create("Pediatria"));
        verify(repository, never()).save(any());
    }

    @Test
    void findAll() {
        when(repository.findAll()).thenReturn(List.of(new Specialty(1L, "Pediatria")));

        assertEquals(1, service.findAll().size());
    }
}
