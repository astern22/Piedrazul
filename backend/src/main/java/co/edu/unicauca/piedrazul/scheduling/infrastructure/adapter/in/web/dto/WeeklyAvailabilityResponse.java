package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.dto;

import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;

import java.time.LocalTime;

public record WeeklyAvailabilityResponse(
        Long id,
        Long professionalId,
        Integer dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        Boolean active
) {

    public static WeeklyAvailabilityResponse from(WeeklyAvailability availability) {
        return new WeeklyAvailabilityResponse(
                availability.getId(),
                availability.getProfessionalId(),
                availability.getDayOfWeek(),
                availability.getStartTime(),
                availability.getEndTime(),
                availability.isActive());
    }
}
