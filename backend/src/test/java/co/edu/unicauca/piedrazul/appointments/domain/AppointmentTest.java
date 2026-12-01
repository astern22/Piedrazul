package co.edu.unicauca.piedrazul.appointments.domain;

import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.model.AppointmentStatus;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class AppointmentTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 5);
    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime TEN = LocalTime.of(10, 0);

    private Appointment scheduledFor(LocalDate date) {
        return Appointment.schedule(10L, 20L, date, NINE, TEN, TODAY);
    }

    @Test
    void schedule_CreatesScheduledAppointment() {
        Appointment appointment = scheduledFor(TODAY.plusDays(3));

        assertEquals(AppointmentStatus.SCHEDULED, appointment.getStatus());
        assertFalse(appointment.isCancelled());
        assertNull(appointment.getId());
    }

    @Test
    void schedule_TodayIsAllowed() {
        assertEquals(TODAY, scheduledFor(TODAY).getAppointmentDate());
    }

    @Test
    void schedule_PastDate_IsRejected() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> scheduledFor(TODAY.minusDays(1)));
        assertEquals("No se puede agendar una cita en una fecha anterior a hoy.", ex.getMessage());
    }

    @Test
    void schedule_StartAfterEnd_IsRejected() {
        assertThrows(BusinessRuleException.class,
                () -> Appointment.schedule(10L, 20L, TODAY.plusDays(1), TEN, NINE, TODAY));
    }

    @Test
    void schedule_WithoutPatient_IsRejected() {
        assertThrows(BusinessRuleException.class,
                () -> Appointment.schedule(null, 20L, TODAY.plusDays(1), NINE, TEN, TODAY));
    }

    @Test
    void cancel_WithReasonAndEnoughNotice_FreesTheSlot() {
        Appointment appointment = scheduledFor(TODAY.plusDays(2));

        appointment.cancel("  Viaje de trabajo  ", TODAY);

        assertTrue(appointment.isCancelled());
        assertEquals("Viaje de trabajo", appointment.getCancellationReason());
    }

    @Test
    void cancel_WithoutReason_IsRejected() {
        Appointment appointment = scheduledFor(TODAY.plusDays(5));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> appointment.cancel("   ", TODAY));
        assertEquals("El motivo de la cancelación es obligatorio.", ex.getMessage());
        assertFalse(appointment.isCancelled());
    }

    @Test
    void cancel_LessThanTwoDaysBefore_IsRejected() {
        Appointment appointment = scheduledFor(TODAY.plusDays(1));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> appointment.cancel("Motivo", TODAY));
        assertEquals("La cita no puede cancelarse con menos de dos dias de anticipación.", ex.getMessage());
    }

    @Test
    void cancel_AlreadyCancelled_IsRejected() {
        Appointment appointment = scheduledFor(TODAY.plusDays(5));
        appointment.cancel("Motivo", TODAY);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> appointment.cancel("Otro motivo", TODAY));
        assertEquals("La cita ya se encuentra cancelada.", ex.getMessage());
    }

    @Test
    void cancelByStaff_DoesNotRequireNoticeButRequiresReason() {
        Appointment tomorrow = scheduledFor(TODAY.plusDays(1));

        assertThrows(BusinessRuleException.class, () -> tomorrow.cancelByStaff(" "));
        tomorrow.cancelByStaff("El medico no puede atender");

        assertTrue(tomorrow.isCancelled());
        assertEquals("El medico no puede atender", tomorrow.getCancellationReason());
        assertThrows(BusinessRuleException.class, () -> tomorrow.cancelByStaff("Otra vez"));
    }

    @Test
    void reschedule_CancelledAppointment_IsRejected() {
        Appointment appointment = scheduledFor(TODAY.plusDays(5));
        appointment.cancel("Motivo", TODAY);

        assertThrows(BusinessRuleException.class, () -> appointment.reschedule(
                10L, 20L, TODAY.plusDays(6), NINE, TEN, TODAY));
    }

    @Test
    void overlaps_AdjacentSlotsDoNotOverlap() {
        Appointment appointment = scheduledFor(TODAY.plusDays(1));

        assertTrue(appointment.overlaps(LocalTime.of(9, 30), LocalTime.of(10, 30)));
        assertFalse(appointment.overlaps(TEN, LocalTime.of(11, 0)));
        assertFalse(appointment.overlaps(LocalTime.of(8, 0), NINE));
    }

    @Test
    void belongsTo_ComparesPatient() {
        Appointment appointment = scheduledFor(TODAY.plusDays(1));

        assertTrue(appointment.belongsTo(10L));
        assertFalse(appointment.belongsTo(99L));
        assertFalse(appointment.belongsTo(null));
    }

    @Test
    void status_AcceptsHistoricalCancelledValues() {
        assertEquals(AppointmentStatus.CANCELLED, AppointmentStatus.from("CANCELADA"));
        assertEquals(AppointmentStatus.CANCELLED, AppointmentStatus.from("canceled"));
        assertEquals(AppointmentStatus.SCHEDULED, AppointmentStatus.from("SCHEDULED"));
        assertEquals(AppointmentStatus.SCHEDULED, AppointmentStatus.from(null));
    }
}
