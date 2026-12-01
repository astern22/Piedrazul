package co.edu.unicauca.piedrazul.appointments.presentation.dto;

import co.edu.unicauca.piedrazul.patients.infrastructure.adapter.in.web.dto.PatientResponse;
import java.util.List;

public record PatientAppointmentHistoryResponse(
        PatientResponse patient,
        List<AppointmentHistoryItemResponse> appointments
) {
}

