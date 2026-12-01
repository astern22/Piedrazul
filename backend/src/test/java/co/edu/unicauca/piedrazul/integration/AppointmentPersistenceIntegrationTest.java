package co.edu.unicauca.piedrazul.integration;

import co.edu.unicauca.piedrazul.appointments.application.port.out.AppointmentRepositoryPort;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.model.AppointmentStatus;
import co.edu.unicauca.piedrazul.common.domain.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integracion del adaptador de persistencia de citas con PostgreSQL: mapeo JPA, estados y
 * el indice unico parcial uk_professional_slot que protege contra reservas simultaneas.
 */
@EnabledIf("co.edu.unicauca.piedrazul.integration.PostgresIntegrationTest#dockerAvailable")
class AppointmentPersistenceIntegrationTest extends PostgresIntegrationTest {

    /** Fecha lejana para no chocar con otras pruebas ni con los datos semilla. */
    private static final LocalDate DATE = LocalDate.of(2035, 3, 5);
    private static final LocalDate TODAY = LocalDate.of(2035, 1, 1);

    @Autowired
    private AppointmentRepositoryPort repository;

    private Appointment newAppointment(int hour) {
        return Appointment.schedule(1L, 1L, DATE, LocalTime.of(hour, 0), LocalTime.of(hour, 30), TODAY);
    }

    @Test
    void savesAndReadsBackTheAggregate() {
        Appointment saved = repository.save(newAppointment(8));

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        Appointment found = repository.findById(saved.getId()).orElseThrow();
        assertEquals(AppointmentStatus.SCHEDULED, found.getStatus());
        assertEquals(LocalTime.of(8, 0), found.getStartTime());
    }

    @Test
    void uniqueIndexRejectsTwoActiveAppointmentsInTheSameSlot() {
        repository.save(newAppointment(10));

        // Simula una reserva simultanea que paso la validacion del caso de uso
        assertThrows(ConflictException.class, () -> repository.save(newAppointment(10)));
    }

    @Test
    void cancelledAppointmentDoesNotBlockTheSlot() {
        Appointment first = repository.save(newAppointment(11));
        first.cancel("Viaje", TODAY);
        repository.save(first);

        Appointment second = repository.save(newAppointment(11));

        assertNotEquals(first.getId(), second.getId());
        assertEquals(2, repository.findByProfessionalIdAndDate(1L, DATE).stream()
                .filter(a -> a.getStartTime().equals(LocalTime.of(11, 0)))
                .count());
    }
}
