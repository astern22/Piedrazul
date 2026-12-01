package co.edu.unicauca.piedrazul.appointments.application.port.in;

import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;

import java.util.List;

/** Historial de citas de un paciente, de la mas reciente a la mas antigua. */
public record PatientAppointmentHistory(
        PatientView patient,
        List<AppointmentHistoryItem> appointments
) {
}
