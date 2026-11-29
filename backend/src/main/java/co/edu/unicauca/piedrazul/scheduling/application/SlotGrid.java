package co.edu.unicauca.piedrazul.scheduling.application;

import co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence.WeeklyAvailabilityEntity;
import co.edu.unicauca.piedrazul.scheduling.presentation.dto.AvailableSlotResponse;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Construye la grilla de franjas de un dia a partir de los horarios semanales de un
 * profesional y la duracion de su cita. Lo comparten el calculo de franjas libres y la
 * validacion de reservas, para que ambos coincidan siempre.
 */
final class SlotGrid {

    private SlotGrid() {
    }

    /**
     * Une los rangos que se cruzan para no generar franjas duplicadas
     * cuando existen horarios solapados registrados previamente.
     */
    static List<LocalTime[]> mergeOverlappingRanges(
            List<WeeklyAvailabilityEntity> availabilities) {

        List<WeeklyAvailabilityEntity> sorted = availabilities.stream()
                .sorted(Comparator.comparing(WeeklyAvailabilityEntity::getStartTime))
                .toList();

        List<LocalTime[]> merged = new ArrayList<>();

        for (WeeklyAvailabilityEntity availability : sorted) {
            if (!merged.isEmpty()) {
                LocalTime[] last = merged.get(merged.size() - 1);
                if (availability.getStartTime().isBefore(last[1])) {
                    if (availability.getEndTime().isAfter(last[1])) {
                        last[1] = availability.getEndTime();
                    }
                    continue;
                }
            }
            merged.add(new LocalTime[]{
                    availability.getStartTime(),
                    availability.getEndTime()
            });
        }

        return merged;
    }

    /**
     * Todas las franjas del dia (libres u ocupadas), en orden, para la duracion indicada.
     */
    static List<AvailableSlotResponse> buildSlots(
            List<WeeklyAvailabilityEntity> availabilities,
            int intervalMinutes) {

        List<AvailableSlotResponse> slots = new ArrayList<>();

        if (intervalMinutes <= 0) {
            return slots;
        }

        for (LocalTime[] range : mergeOverlappingRanges(availabilities)) {
            LocalTime current = range[0];

            while (!current.plusMinutes(intervalMinutes).isAfter(range[1])) {
                LocalTime end = current.plusMinutes(intervalMinutes);

                // Si la suma cruza la medianoche LocalTime da la vuelta: se corta aqui
                if (!end.isAfter(current)) {
                    break;
                }

                slots.add(new AvailableSlotResponse(current, end));
                current = end;
            }
        }

        return slots;
    }
}
