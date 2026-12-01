package co.edu.unicauca.piedrazul.professionals.domain;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.professionals.domain.model.Professional;
import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfessionalTest {

    @Test
    void create_IsActive() {
        Professional professional = Professional.create(1L, 2L, 30);

        assertTrue(professional.isActive());
        assertEquals(30, professional.intervalMinutesOrZero());
    }

    @Test
    void changeAppointmentInterval_ValidatesRange() {
        Professional professional = Professional.create(1L, 2L, 30);

        assertThrows(BusinessRuleException.class, () -> professional.changeAppointmentInterval(4));
        assertThrows(BusinessRuleException.class, () -> professional.changeAppointmentInterval(481));
        assertThrows(BusinessRuleException.class, () -> professional.changeAppointmentInterval(null));

        professional.changeAppointmentInterval(45);
        assertEquals(45, professional.getAppointmentIntervalMinutes());
    }

    @Test
    void changeAppointmentInterval_InactiveProfessional_IsRejected() {
        Professional professional = new Professional(1L, 1L, 2L, 30, false);

        assertThrows(BusinessRuleException.class, () -> professional.changeAppointmentInterval(45));
        assertEquals(30, professional.getAppointmentIntervalMinutes());
    }

    @Test
    void specialty_NameIsRequiredAndTrimmed() {
        assertEquals("Pediatria", Specialty.create("  Pediatria ").getName());
        assertThrows(BusinessRuleException.class, () -> Specialty.create(" "));
    }
}
