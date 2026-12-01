package co.edu.unicauca.piedrazul.appointments.application.port.out;

import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Puerto de salida: persistencia de citas. */
public interface AppointmentRepositoryPort {

    /**
     * Guarda la cita.
     *
     * @throws co.edu.unicauca.piedrazul.common.domain.exception.ConflictException si otra
     *         reserva simultanea ya tomo la franja
     */
    Appointment save(Appointment appointment);

    Optional<Appointment> findById(Long id);

    List<Appointment> findAll();

    List<Appointment> findByProfessionalId(Long professionalId);

    List<Appointment> findByDate(LocalDate date);

    List<Appointment> findByProfessionalIdAndDate(Long professionalId, LocalDate date);

    List<Appointment> findByPatientId(Long patientId);

    /** Citas entre dos fechas (inclusive); base de los reportes por mes. */
    List<Appointment> findByDateBetween(LocalDate startDate, LocalDate endDate);

    void deleteById(Long id);
}
