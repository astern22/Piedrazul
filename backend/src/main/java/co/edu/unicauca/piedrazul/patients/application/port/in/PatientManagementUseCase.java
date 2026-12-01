package co.edu.unicauca.piedrazul.patients.application.port.in;

/** Alta, modificacion y baja de pacientes (personal de Piedrazul). */
public interface PatientManagementUseCase {

    PatientView create(SavePatientCommand command);

    PatientView update(Long id, SavePatientCommand command);

    void delete(Long id);
}
