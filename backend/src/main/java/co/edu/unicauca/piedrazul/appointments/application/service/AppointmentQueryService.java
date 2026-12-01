package co.edu.unicauca.piedrazul.appointments.application.service;

import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentHistoryItem;
import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentListItem;
import co.edu.unicauca.piedrazul.appointments.application.port.in.AppointmentQueryUseCase;
import co.edu.unicauca.piedrazul.appointments.application.port.in.PatientAppointmentHistory;
import co.edu.unicauca.piedrazul.appointments.application.port.out.AppointmentRepositoryPort;
import co.edu.unicauca.piedrazul.appointments.domain.model.Appointment;
import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;
import co.edu.unicauca.piedrazul.common.domain.exception.NotFoundException;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientQueryUseCase;
import co.edu.unicauca.piedrazul.patients.application.port.in.PatientView;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalQueryUseCase;
import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Casos de uso de solo lectura sobre citas. */
@Service
public class AppointmentQueryService implements AppointmentQueryUseCase {

    private static final Comparator<Appointment> CHRONOLOGICAL = Comparator
            .comparing(Appointment::getAppointmentDate)
            .thenComparing(Appointment::getStartTime);

    private final AppointmentRepositoryPort repository;
    private final PatientQueryUseCase patientQuery;
    private final ProfessionalQueryUseCase professionalQuery;

    public AppointmentQueryService(AppointmentRepositoryPort repository,
                                   PatientQueryUseCase patientQuery,
                                   ProfessionalQueryUseCase professionalQuery) {
        this.repository = repository;
        this.patientQuery = patientQuery;
        this.professionalQuery = professionalQuery;
    }

    @Override
    public Optional<Appointment> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public List<Appointment> findAll() {
        return repository.findAll().stream().sorted(CHRONOLOGICAL).toList();
    }

    @Override
    public List<Appointment> findByProfessional(Long professionalId) {
        return repository.findByProfessionalId(professionalId).stream().sorted(CHRONOLOGICAL).toList();
    }

    @Override
    public List<Appointment> findByPatient(Long patientId) {
        return repository.findByPatientId(patientId).stream().sorted(CHRONOLOGICAL).toList();
    }

    @Override
    public List<Appointment> findMine(String username, Long professionalId, LocalDate date) {
        return repository.findByPatientId(patientIdOf(username)).stream()
                .filter(a -> professionalId == null || professionalId.equals(a.getProfessionalId()))
                .filter(a -> date == null || date.equals(a.getAppointmentDate()))
                .sorted(CHRONOLOGICAL)
                .toList();
    }

    @Override
    public List<Appointment> search(Long professionalId, LocalDate date) {
        if (professionalId == null && date == null) {
            throw new BusinessRuleException("Debes indicar un profesional o una fecha.");
        }
        return findFiltered(professionalId, date).stream()
                .filter(appointment -> !appointment.isCancelled())
                .sorted(CHRONOLOGICAL)
                .toList();
    }

    @Override
    public List<Appointment> findActiveByProfessionalAndDate(Long professionalId, LocalDate date) {
        return repository.findByProfessionalIdAndDate(professionalId, date).stream()
                .filter(appointment -> !appointment.isCancelled())
                .sorted(CHRONOLOGICAL)
                .toList();
    }

    /**
     * Citas con los datos del paciente y del profesional ya resueltos (nombre, documento,
     * celular, especialidad), ordenadas por fecha y hora. Los filtros son opcionales; por
     * defecto omite las canceladas.
     */
    @Override
    public List<AppointmentListItem> list(Long professionalId, LocalDate date, boolean includeCancelled) {
        List<Appointment> appointments = findFiltered(professionalId, date).stream()
                .filter(appointment -> includeCancelled || !appointment.isCancelled())
                .sorted(CHRONOLOGICAL)
                .toList();

        if (appointments.isEmpty()) {
            return List.of();
        }

        Map<Long, PatientView> patients = patientQuery.findByIds(appointments.stream()
                .map(Appointment::getPatientId).filter(Objects::nonNull).toList());
        Map<Long, ProfessionalView> professionals = professionalsOf(appointments);

        return appointments.stream().map(a -> {
            PatientView patient = patients.get(a.getPatientId());
            ProfessionalView professional = professionals.get(a.getProfessionalId());
            return new AppointmentListItem(
                    a.getId(),
                    a.getPatientId(),
                    patient != null ? patient.fullName() : null,
                    patient != null ? patient.documentNumber() : null,
                    patient != null ? patient.phone() : null,
                    a.getProfessionalId(),
                    professionalName(professional, a.getProfessionalId()),
                    professional != null ? professional.specialtyName() : null,
                    a.getAppointmentDate(),
                    a.getStartTime(),
                    a.getEndTime(),
                    a.getStatus().name(),
                    a.getCancellationReason());
        }).toList();
    }

    /** Historial cronologico (mas reciente primero) de un paciente a partir de su cedula. */
    @Override
    public PatientAppointmentHistory historyByDocument(String documentNumber) {
        if (documentNumber == null || !documentNumber.trim().matches("^\\d+$")) {
            throw new BusinessRuleException("El campo es obligatorio y solo acepta caracteres numéricos válidos.");
        }

        PatientView patient = patientQuery.findOptionalByDocumentNumber(documentNumber.trim())
                .orElseThrow(() -> new NotFoundException(
                        "No se encontró ningún paciente registrado con la cédula ingresada"));

        List<Appointment> appointments = repository.findByPatientId(patient.id()).stream()
                .sorted(CHRONOLOGICAL.reversed())
                .toList();

        if (appointments.isEmpty()) {
            return new PatientAppointmentHistory(patient, List.of());
        }

        Map<Long, ProfessionalView> professionals = professionalsOf(appointments);

        List<AppointmentHistoryItem> items = appointments.stream().map(a -> {
            ProfessionalView professional = professionals.get(a.getProfessionalId());
            String specialty = professional != null && professional.specialtyName() != null
                    ? professional.specialtyName() : "General";
            return new AppointmentHistoryItem(
                    a.getId(),
                    a.getPatientId(),
                    a.getProfessionalId(),
                    a.getAppointmentDate(),
                    a.getStartTime(),
                    a.getEndTime(),
                    professionalName(professional, a.getProfessionalId()),
                    specialty,
                    a.getStatus().name());
        }).toList();

        return new PatientAppointmentHistory(patient, items);
    }

    @Override
    public Long patientIdOf(String username) {
        return patientQuery.findByUsername(username).id();
    }

    private List<Appointment> findFiltered(Long professionalId, LocalDate date) {
        if (professionalId != null && date != null) {
            return repository.findByProfessionalIdAndDate(professionalId, date);
        }
        if (professionalId != null) {
            return repository.findByProfessionalId(professionalId);
        }
        if (date != null) {
            return repository.findByDate(date);
        }
        return repository.findAll();
    }

    private Map<Long, ProfessionalView> professionalsOf(List<Appointment> appointments) {
        return professionalQuery.findByIds(appointments.stream()
                .map(Appointment::getProfessionalId).filter(Objects::nonNull).toList());
    }

    private static String professionalName(ProfessionalView professional, Long professionalId) {
        return professional != null ? professional.displayName() : "Profesional #" + professionalId;
    }
}
