package co.edu.unicauca.piedrazul.scheduling.domain.service;

import co.edu.unicauca.piedrazul.scheduling.domain.model.TimeSlot;
import co.edu.unicauca.piedrazul.scheduling.domain.model.WeeklyAvailability;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Servicio de dominio: construye la grilla de franjas de un dia a partir de los horarios
 * semanales de un profesional y la duracion de su cita. Lo comparten el calculo de franjas
 * libres y la validacion de reservas, para que ambos coincidan siempre.
 */
public final class SlotGrid {

    private SlotGrid() {
    }

    /**
     * Une los rangos que se cruzan para no generar franjas duplicadas cuando existen
     * horarios solapados registrados previamente.
     */
    public static List<TimeSlot> mergeOverlappingRanges(List<WeeklyAvailability> availabilities) {
        List<WeeklyAvailability> sorted = availabilities.stream()
                .sorted(Comparator.comparing(WeeklyAvailability::getStartTime))
                .toList();

        List<LocalTime[]> merged = new ArrayList<>();
        for (WeeklyAvailability availability : sorted) {
            if (!merged.isEmpty()) {
                LocalTime[] last = merged.get(merged.size() - 1);
                if (availability.getStartTime().isBefore(last[1])) {
                    if (availability.getEndTime().isAfter(last[1])) {
                        last[1] = availability.getEndTime();
                    }
                    continue;
                }
            }
            merged.add(new LocalTime[]{availability.getStartTime(), availability.getEndTime()});
        }

        return merged.stream().map(range -> new TimeSlot(range[0], range[1])).toList();
    }

    /** Todas las franjas del dia (libres u ocupadas), en orden, para la duracion indicada. */
    public static List<TimeSlot> buildSlots(List<WeeklyAvailability> availabilities, int intervalMinutes) {
        List<TimeSlot> slots = new ArrayList<>();
        if (intervalMinutes <= 0) {
            return slots;
        }

        for (TimeSlot range : mergeOverlappingRanges(availabilities)) {
            LocalTime current = range.startTime();

            while (!current.plusMinutes(intervalMinutes).isAfter(range.endTime())) {
                LocalTime end = current.plusMinutes(intervalMinutes);

                // Si la suma cruza la medianoche LocalTime da la vuelta: se corta aqui
                if (!end.isAfter(current)) {
                    break;
                }

                slots.add(new TimeSlot(current, end));
                current = end;
            }
        }
        return slots;
    }
}
