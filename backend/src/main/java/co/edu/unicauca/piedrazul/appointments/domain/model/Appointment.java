package co.edu.unicauca.piedrazul.appointments.domain.model;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Cita medica (raiz del agregado). Concentra las reglas que dependen solo de la propia
 * cita: datos obligatorios, fecha no pasada, cancelacion con anticipacion y motivo.
 * Las reglas que dependen de otros datos (disponibilidad del profesional, ventana de
 * agendamiento, cruces con otras citas) las aplican los casos de uso.
 */
public class Appointment {

    /** Minimo de dias de anticipacion para que el paciente cancele. */
    public static final int MIN_CANCELLATION_NOTICE_DAYS = 2;

    private Long id;
    private Long patientId;
    private Long professionalId;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private AppointmentStatus status;
    private String cancellationReason;
    private LocalDateTime createdAt;

    public Appointment(Long id, Long patientId, Long professionalId, LocalDate appointmentDate,
                       LocalTime startTime, LocalTime endTime, AppointmentStatus status,
                       String cancellationReason, LocalDateTime createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.professionalId = professionalId;
        this.appointmentDate = appointmentDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status == null ? AppointmentStatus.SCHEDULED : status;
        this.cancellationReason = cancellationReason;
        this.createdAt = createdAt;
    }

    /** Agenda una cita nueva (estado SCHEDULED). */
    public static Appointment schedule(Long patientId, Long professionalId, LocalDate date,
                                       LocalTime startTime, LocalTime endTime, LocalDate today) {
        validate(patientId, professionalId, date, startTime, endTime, today);
        return new Appointment(null, patientId, professionalId, date, startTime, endTime,
                AppointmentStatus.SCHEDULED, null, null);
    }

    /** Cambia paciente, profesional u horario de una cita vigente. */
    public void reschedule(Long newPatientId, Long newProfessionalId, LocalDate date,
                           LocalTime newStart, LocalTime newEnd, LocalDate today) {
        if (isCancelled()) {
            throw new BusinessRuleException("No se puede modificar una cita cancelada.");
        }
        validate(newPatientId, newProfessionalId, date, newStart, newEnd, today);
        this.patientId = newPatientId;
        this.professionalId = newProfessionalId;
        this.appointmentDate = date;
        this.startTime = newStart;
        this.endTime = newEnd;
    }

    /** El paciente cancela la cita para liberar el espacio (minimo dos dias antes y con motivo). */
    public void cancel(String reason, LocalDate today) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new BusinessRuleException("El motivo de la cancelación es obligatorio.");
        }
        if (isCancelled()) {
            throw new BusinessRuleException("La cita ya se encuentra cancelada.");
        }
        long daysLeft = ChronoUnit.DAYS.between(today, appointmentDate);
        if (daysLeft < MIN_CANCELLATION_NOTICE_DAYS) {
            throw new BusinessRuleException(
                    "La cita no puede cancelarse con menos de dos dias de anticipación.");
        }
        this.status = AppointmentStatus.CANCELLED;
        this.cancellationReason = reason.trim();
    }

    /**
     * El personal (agendador o administrador) cancela la cita, por ejemplo porque el medico
     * no puede atender. No aplica la anticipacion minima del paciente, pero exige motivo y
     * conserva la cita en el historial y en los reportes.
     */
    public void cancelByStaff(String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new BusinessRuleException("El motivo de la cancelación es obligatorio.");
        }
        if (isCancelled()) {
            throw new BusinessRuleException("La cita ya se encuentra cancelada.");
        }
        this.status = AppointmentStatus.CANCELLED;
        this.cancellationReason = reason.trim();
    }

    public boolean isCancelled() {
        return status == AppointmentStatus.CANCELLED;
    }

    /** Se cruza con el rango indicado (las citas contiguas no se cruzan). */
    public boolean overlaps(LocalTime otherStart, LocalTime otherEnd) {
        return startTime.isBefore(otherEnd) && endTime.isAfter(otherStart);
    }

    public boolean belongsTo(Long otherPatientId) {
        return otherPatientId != null && Objects.equals(patientId, otherPatientId);
    }

    private static void validate(Long patientId, Long professionalId, LocalDate date,
                                 LocalTime startTime, LocalTime endTime, LocalDate today) {
        if (patientId == null) {
            throw new BusinessRuleException("El paciente es obligatorio.");
        }
        if (professionalId == null) {
            throw new BusinessRuleException("El profesional es obligatorio.");
        }
        if (date == null || startTime == null || endTime == null) {
            throw new BusinessRuleException("La fecha y la franja horaria son obligatorias.");
        }
        if (!startTime.isBefore(endTime)) {
            throw new BusinessRuleException("La hora de inicio debe ser anterior a la hora de finalizacion.");
        }
        if (date.isBefore(today)) {
            throw new BusinessRuleException("No se puede agendar una cita en una fecha anterior a hoy.");
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getProfessionalId() {
        return professionalId;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
