package co.edu.unicauca.piedrazul.appointments.application.port.in;

import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;

/** Cancelacion de citas: la cita queda CANCELLED con su motivo y libera la franja. */
public interface CancelAppointmentUseCase {

    /** El paciente cancela una cita propia (minimo dos dias antes y con justificacion). */
    Appointment cancelOwnAppointment(Long appointmentId, String username, String reason);

    /** El agendador o el administrador cancela cualquier cita (con justificacion). */
    Appointment cancelAsStaff(Long appointmentId, String reason);
}
