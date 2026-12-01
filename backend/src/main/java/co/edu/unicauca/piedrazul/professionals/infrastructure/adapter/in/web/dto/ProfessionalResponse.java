package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto;

import co.edu.unicauca.piedrazul.professionals.application.port.in.ProfessionalView;

public record ProfessionalResponse(
        Long id,
        Long userId,
        String fullName,
        Long specialtyId,
        String specialtyName,
        Integer appointmentIntervalMinutes,
        Boolean active
) {

    public static ProfessionalResponse from(ProfessionalView view) {
        return new ProfessionalResponse(
                view.id(),
                view.userId(),
                view.fullName(),
                view.specialtyId(),
                view.specialtyName(),
                view.appointmentIntervalMinutes(),
                view.active());
    }
}
