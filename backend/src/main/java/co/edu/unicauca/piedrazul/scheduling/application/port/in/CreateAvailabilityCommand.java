package co.edu.unicauca.piedrazul.scheduling.application.port.in;

import java.time.LocalTime;

public record CreateAvailabilityCommand(
        Long professionalId,
        Integer dayOfWeek,
        LocalTime startTime,
        LocalTime endTime
) {
}
