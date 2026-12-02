package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.patients.domain.model.Patient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientPersistenceAdapterTest {

    @Mock
    private PatientJpaRepository jpaRepository;

    @InjectMocks
    private PatientPersistenceAdapter adapter;

    @Test
    void save_MapsDomainToEntityAndBack() {
        Patient patient = Patient.create("123", "300", LocalDate.of(2000, 1, 1), 7L);
        when(jpaRepository.save(any(PatientJpaEntity.class))).thenAnswer(i -> {
            PatientJpaEntity e = i.getArgument(0);
            assertNull(e.getId());
            assertEquals("123", e.getDocumentNumber());
            assertEquals(7L, e.getUserId());
            return new PatientJpaEntity(1L, e.getUserId(), e.getDocumentNumber(), e.getPhone(), e.getBirthDate());
        });

        Patient saved = adapter.save(patient);

        verify(jpaRepository).save(any(PatientJpaEntity.class));

        assertEquals(1L, saved.getId());
        assertEquals("300", saved.getPhone());
        assertEquals(LocalDate.of(2000, 1, 1), saved.getBirthDate());
    }

    @Test
    void findByDocumentNumber_MapsToDomain() {
        when(jpaRepository.findByDocumentNumber("123"))
                .thenReturn(Optional.of(new PatientJpaEntity(1L, 7L, "123", null, null)));

        Patient found = adapter.findByDocumentNumber("123").orElseThrow();

        assertEquals(1L, found.getId());
        assertTrue(found.isLinkedTo(7L));
    }
}
