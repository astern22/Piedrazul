package co.edu.unicauca.piedrazul.patients.application.port.in;

public interface UpdatePatientUseCase {

    PatientDetails update(Long id, PatientCommand command);
}
