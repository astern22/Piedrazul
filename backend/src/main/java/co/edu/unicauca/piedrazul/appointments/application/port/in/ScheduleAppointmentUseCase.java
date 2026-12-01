package co.edu.unicauca.piedrazul.appointments.application.port.in;

import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;

/** Agendar, reprogramar y eliminar citas. */
public interface ScheduleAppointmentUseCase {

    Appointment schedule(AppointmentCommand command);

    Appointment reschedule(Long appointmentId, AppointmentCommand command);

    void delete(Long appointmentId);
}
