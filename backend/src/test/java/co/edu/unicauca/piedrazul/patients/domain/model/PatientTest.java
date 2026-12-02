package co.edu.unicauca.piedrazul.patients.domain.model;

import co.edu.unicauca.piedrazul.patients.domain.exception.PatientDomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PatientTest {

    @Test
    void create_NormalizesDocumentAndPhone() {
        Patient patient = Patient.create("  123  ", " 300 ", LocalDate.of(2000, 1, 1), null);

        assertNull(patient.getId());
        assertEquals("123", patient.getDocumentNumber());
        assertEquals("300", patient.getPhone());
        assertFalse(patient.isLinkedToUser());
    }

    @Test
    void create_BlankDocument_Throws() {
        assertThrows(PatientDomainException.class, () -> Patient.create("  ", null, null, null));
        assertThrows(PatientDomainException.class, () -> Patient.create(null, null, null, null));
    }

    @Test
    void linkToUser_SetsUser() {
        Patient patient = Patient.restore(1L, null, "123", null, null);

        patient.linkToUser(7L);

        assertTrue(patient.isLinkedToUser());
        assertTrue(patient.isLinkedTo(7L));
    }

    @Test
    void linkToUser_Null_Throws() {
        Patient patient = Patient.restore(1L, null, "123", null, null);

        assertThrows(PatientDomainException.class, () -> patient.linkToUser(null));
    }

    @Test
    void hasDocumentNumber_IgnoresSurroundingSpaces() {
        Patient patient = Patient.restore(1L, null, "123", null, null);

        assertTrue(patient.hasDocumentNumber(" 123 "));
        assertFalse(patient.hasDocumentNumber("456"));
        assertFalse(patient.hasDocumentNumber(null));
    }

    @Test
    void isSamePatient_ComparesIds() {
        Patient a = Patient.restore(1L, null, "123", null, null);

        assertTrue(a.isSamePatient(Patient.restore(1L, null, "999", null, null)));
        assertFalse(a.isSamePatient(Patient.restore(2L, null, "123", null, null)));
        assertFalse(Patient.create("123", null, null, null).isSamePatient(a));
    }
}
