package co.edu.unicauca.piedrazul.patients.infrastructure.adapter.out.persistence;

import co.edu.unicauca.piedrazul.patients.domain.model.Patient;

final class PatientPersistenceMapper {

    private PatientPersistenceMapper() {
    }

    static Patient toDomain(PatientJpaEntity entity) {
        return Patient.restore(
                entity.getId(),
                entity.getUserId(),
                entity.getDocumentNumber(),
                entity.getPhone(),
                entity.getBirthDate());
    }

    static PatientJpaEntity toEntity(Patient patient) {
        return new PatientJpaEntity(
                patient.getId(),
                patient.getUserId(),
                patient.getDocumentNumber(),
                patient.getPhone(),
                patient.getBirthDate());
    }
}
