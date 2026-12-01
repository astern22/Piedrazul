package co.edu.unicauca.piedrazul.appointments.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.appointments.application.port.out.AppointmentRepositoryPort;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.appointments.domain.model.AppointmentStatus;
import co.edu.unicauca.piedrazul.common.domain.exception.ConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Adaptador de salida: implementa el puerto de citas con Spring Data JPA. */
@Component
public class AppointmentPersistenceAdapter implements AppointmentRepositoryPort {

    private final AppointmentJpaRepository repository;

    public AppointmentPersistenceAdapter(AppointmentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Appointment save(Appointment appointment) {
        try {
            return toDomain(repository.saveAndFlush(toEntity(appointment)));
        } catch (DataIntegrityViolationException e) {
            // Dos reservas simultaneas: el indice unico uk_professional_slot rechaza la segunda
            throw new ConflictException("El horario ya no está disponible. Por favor selecciona otra franja.");
        }
    }

    @Override
    public Optional<Appointment> findById(Long id) {
        return repository.findById(id).map(AppointmentPersistenceAdapter::toDomain);
    }

    @Override
    public List<Appointment> findAll() {
        return toDomain(repository.findAll());
    }

    @Override
    public List<Appointment> findByProfessionalId(Long professionalId) {
        return toDomain(repository.findByProfessionalId(professionalId));
    }

    @Override
    public List<Appointment> findByDate(LocalDate date) {
        return toDomain(repository.findByAppointmentDate(date));
    }

    @Override
    public List<Appointment> findByProfessionalIdAndDate(Long professionalId, LocalDate date) {
        return toDomain(repository.findByProfessionalIdAndAppointmentDate(professionalId, date));
    }

    @Override
    public List<Appointment> findByPatientId(Long patientId) {
        return toDomain(repository.findByPatientId(patientId));
    }

    @Override
    public List<Appointment> findByDateBetween(LocalDate startDate, LocalDate endDate) {
        return toDomain(repository.findByAppointmentDateBetween(startDate, endDate));
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }

    private static List<Appointment> toDomain(List<AppointmentEntity> entities) {
        return entities.stream().map(AppointmentPersistenceAdapter::toDomain).toList();
    }

    static Appointment toDomain(AppointmentEntity entity) {
        return new Appointment(
                entity.getId(),
                entity.getPatientId(),
                entity.getProfessionalId(),
                entity.getAppointmentDate(),
                entity.getStartTime(),
                entity.getEndTime(),
                AppointmentStatus.from(entity.getStatus()),
                entity.getCancellationReason(),
                entity.getCreatedAt());
    }

    static AppointmentEntity toEntity(Appointment appointment) {
        AppointmentEntity entity = new AppointmentEntity();
        entity.setId(appointment.getId());
        entity.setPatientId(appointment.getPatientId());
        entity.setProfessionalId(appointment.getProfessionalId());
        entity.setAppointmentDate(appointment.getAppointmentDate());
        entity.setStartTime(appointment.getStartTime());
        entity.setEndTime(appointment.getEndTime());
        entity.setStatus(appointment.getStatus().name());
        entity.setCancellationReason(appointment.getCancellationReason());
        entity.setCreatedAt(appointment.getCreatedAt());
        return entity;
    }
}
