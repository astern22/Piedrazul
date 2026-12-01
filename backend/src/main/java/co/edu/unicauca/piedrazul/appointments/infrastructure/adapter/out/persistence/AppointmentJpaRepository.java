package co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AppointmentJpaRepository extends JpaRepository<AppointmentEntity, Long> {

    List<AppointmentEntity> findByProfessionalId(Long professionalId);

    List<AppointmentEntity> findByAppointmentDate(LocalDate appointmentDate);

    List<AppointmentEntity> findByProfessionalIdAndAppointmentDate(Long professionalId, LocalDate appointmentDate);

    List<AppointmentEntity> findByPatientId(Long patientId);

    List<AppointmentEntity> findByAppointmentDateBetween(LocalDate startDate, LocalDate endDate);
}
