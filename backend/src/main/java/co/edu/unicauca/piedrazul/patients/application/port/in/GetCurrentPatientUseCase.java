package co.edu.unicauca.piedrazul.patients.application.port.in;

/** Paciente vinculado al usuario autenticado en la peticion actual. */
public interface GetCurrentPatientUseCase {

    PatientDetails getCurrentPatient();
}
