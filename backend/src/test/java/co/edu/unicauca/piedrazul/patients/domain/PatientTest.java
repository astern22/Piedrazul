package co.edu.unicauca.piedrazul.patients.domain;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.patients.domain.model.Patient;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PatientTest {

    @Test
    void create_TrimsDocumentAndPhone() {
        Patient patient = Patient.create("  1061000  ", " 3001234567 ", null, null);

        assertEquals("1061000", patient.getDocumentNumber());
        assertEquals("3001234567", patient.getPhone());
        assertFalse(patient.hasAccount());
    }

    @Test
    void create_DocumentMustBeNumeric() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> Patient.create("10A61", null, null, null));
        assertEquals("El numero de documento solo admite caracteres numericos", ex.getMessage());
    }

    @Test
    void create_DocumentIsRequired() {
        assertThrows(BusinessRuleException.class, () -> Patient.create("  ", null, null, null));
    }

    @Test
    void linkAccount_OnlyOneAccountPerPatient() {
        Patient patient = Patient.create("1061000", null, null, null);

        patient.linkAccount(5L);
        assertTrue(patient.hasAccount());
        assertTrue(patient.isLinkedTo(5L));

        patient.linkAccount(5L);
        assertThrows(BusinessRuleException.class, () -> patient.linkAccount(6L));
    }
}
