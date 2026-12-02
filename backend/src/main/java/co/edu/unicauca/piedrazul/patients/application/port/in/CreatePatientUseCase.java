package co.edu.unicauca.piedrazul.patients.application.port.in;

public interface CreatePatientUseCase {

    PatientDetails create(PatientCommand command);
}
