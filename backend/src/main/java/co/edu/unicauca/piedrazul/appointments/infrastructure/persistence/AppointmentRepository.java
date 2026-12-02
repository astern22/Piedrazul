package co.edu.unicauca.piedrazul.appointments.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<AppointmentEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AppointmentEntity a where a.id = :id")
    Optional<AppointmentEntity> findByIdForUpdate(@Param("id") Long id);

    List<AppointmentEntity> findByProfessionalId(Long professionalId);
    List<AppointmentEntity> findByAppointmentDate(LocalDate appointmentDate);
    List<AppointmentEntity> findByProfessionalIdAndAppointmentDate(Long professionalId, LocalDate appointmentDate);
    List<AppointmentEntity> findByPatientId(Long patientId);
    List<AppointmentEntity> findByPatientIdOrderByAppointmentDateDescStartTimeDesc(Long patientId);

    /** Citas entre dos fechas (inclusive); base de los reportes por mes. */
    List<AppointmentEntity> findByAppointmentDateBetween(LocalDate startDate, LocalDate endDate);
}

