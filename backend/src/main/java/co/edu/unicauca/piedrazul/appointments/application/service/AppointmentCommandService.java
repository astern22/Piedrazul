package co.edu.unicauca.piedrazul.appointments.application.service;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentCommand;
import co.edu.unicauca.piedrazul.appointments.application.port.in.CancelAppointmentUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.ScheduleAppointmentUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.out.AppointmentRepositoryPort;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.ConflictException;
import co.edu.unicauca.piedrazul.common.domain.exception.ForbiddenOperationException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientQueryUseCase;
import co.edu.unicauca.piedrazul.scheduling.application.port.in.ValidateBookingUseCase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/** Casos de uso que modifican citas. */
@Service
public class AppointmentCommandService implements ScheduleAppointmentUseCase, CancelAppointmentUseCase {

    static final String SLOT_TAKEN_MESSAGE =
            "El horario ya no está disponible. Por favor selecciona otra franja.";

    private final AppointmentRepositoryPort repository;
    private final ValidateBookingUseCase bookingRules;
    private final PatientQueryUseCase patientQuery;
    private final Clock clock;

    public AppointmentCommandService(AppointmentRepositoryPort repository,
                                     ValidateBookingUseCase bookingRules,
                                     PatientQueryUseCase patientQuery,
                                     Clock clock) {
        this.repository = repository;
        this.bookingRules = bookingRules;
        this.patientQuery = patientQuery;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Appointment schedule(AppointmentCommand command) {
        Appointment appointment = Appointment.schedule(
                command.patientId(),
                command.professionalId(),
                command.appointmentDate(),
                command.startTime(),
                command.endTime(),
                LocalDate.now(clock));

        // El paciente debe existir (lanza NotFoundException si no)
        patientQuery.findById(command.patientId());

        // Profesional activo, fecha dentro de la ventana y franja real de su disponibilidad
        bookingRules.validateBookable(
                command.professionalId(), command.appointmentDate(), command.startTime(), command.endTime());

        ensureSlotIsFree(appointment, null);
        return repository.save(appointment);
    }

    @Override
    @Transactional
    public Appointment reschedule(Long appointmentId, AppointmentCommand command) {
        Appointment appointment = findAppointment(appointmentId);
        appointment.reschedule(
                command.patientId(),
                command.professionalId(),
                command.appointmentDate(),
                command.startTime(),
                command.endTime(),
                LocalDate.now(clock));

        patientQuery.findById(command.patientId());
        bookingRules.validateBookable(
                command.professionalId(), command.appointmentDate(), command.startTime(), command.endTime());

        ensureSlotIsFree(appointment, appointmentId);
        return repository.save(appointment);
    }

    @Override
    @Transactional
    public void delete(Long appointmentId) {
        findAppointment(appointmentId);
        repository.deleteById(appointmentId);
    }

    @Override
    @Transactional
    public Appointment cancelOwnAppointment(Long appointmentId, String username, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new BusinessRuleException("El motivo de la cancelación es obligatorio.");
        }

        Appointment appointment = findAppointment(appointmentId);

        Long patientId = patientQuery.findByUsername(username).id();
        if (!appointment.belongsTo(patientId)) {
            throw new ForbiddenOperationException("No tienes permiso para cancelar esta cita.");
        }

        appointment.cancel(reason, LocalDate.now(clock));
        return repository.save(appointment);
    }

    @Override
    @Transactional
    public Appointment cancelAsStaff(Long appointmentId, String reason) {
        Appointment appointment = findAppointment(appointmentId);
        appointment.cancelByStaff(reason);
        return repository.save(appointment);
    }

    /**
     * Rechaza la cita si el profesional ya tiene otra cita (no cancelada) que se cruza con el
     * horario solicitado en esa fecha. El indice unico de la base de datos cubre ademas las
     * reservas simultaneas.
     */
    private void ensureSlotIsFree(Appointment appointment, Long ignoredAppointmentId) {
        boolean overlaps = repository
                .findByProfessionalIdAndDate(appointment.getProfessionalId(), appointment.getAppointmentDate())
                .stream()
                .filter(existing -> !existing.isCancelled())
                .filter(existing -> !Objects.equals(existing.getId(), ignoredAppointmentId))
                .anyMatch(existing -> existing.overlaps(appointment.getStartTime(), appointment.getEndTime()));

        if (overlaps) {
            throw new ConflictException(SLOT_TAKEN_MESSAGE);
        }
    }

    private Appointment findAppointment(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cita no encontrada"));
    }
}
