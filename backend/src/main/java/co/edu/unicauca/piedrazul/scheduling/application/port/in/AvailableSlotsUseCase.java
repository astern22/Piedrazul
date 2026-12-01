package co.edu.unicauca.piedrazul.scheduling.application.port.in;

import co.edu.unicauca.piedrazul.scheduling.domain.model.TimeSlot;

import java.time.LocalDate;
import java.util.List;

/** Franjas libres que se le muestran al paciente para agendar. */
public interface AvailableSlotsUseCase {

    List<TimeSlot> getAvailableSlots(Long professionalId, LocalDate date);
}
