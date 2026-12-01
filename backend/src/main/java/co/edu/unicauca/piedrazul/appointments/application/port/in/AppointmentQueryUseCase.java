package co.edu.unicauca.piedrazul.appointments.application.port.in;

import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Consultas de citas. */
public interface AppointmentQueryUseCase {

    Optional<Appointment> findById(Long id);

    List<Appointment> findAll();

    List<Appointment> findByProfessional(Long professionalId);

    List<Appointment> findByPatient(Long patientId);

    /** Citas del paciente de la sesion; los filtros se aplican dentro de sus propias citas. */
    List<Appointment> findMine(String username, Long professionalId, LocalDate date);

    /** Citas vigentes por profesional y/o fecha (al menos un filtro). */
    List<Appointment> search(Long professionalId, LocalDate date);

    /** Citas vigentes (no canceladas) de un profesional en una fecha. */
    List<Appointment> findActiveByProfessionalAndDate(Long professionalId, LocalDate date);

    /** Listado enriquecido para la tabla del personal y la exportacion CSV. */
    List<AppointmentListItem> list(Long professionalId, LocalDate date, boolean includeCancelled);

    /** Historial de citas a partir de la cedula del paciente. */
    PatientAppointmentHistory historyByDocument(String documentNumber);

    /** Id del paciente vinculado al nombre de usuario (se toma del token, nunca del cliente). */
    Long patientIdOf(String username);
}
