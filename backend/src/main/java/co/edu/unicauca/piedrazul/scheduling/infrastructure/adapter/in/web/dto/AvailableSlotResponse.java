package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.in.web.dto;

import java.time.LocalTime;

public record AvailableSlotResponse(
        LocalTime startTime,
        LocalTime endTime
) {
}
