package co.edu.unicauca.piedrazul.appointments.domain;

import java.util.Arrays;

/** Motivos de cancelacion de la lista (CR-01). "Otro" exige escribir el motivo. */
public enum CancellationReason {
    VIAJE("Viaje"),
    SALUD("Salud"),
    TRABAJO("Trabajo"),
    OTRO("Otro");

    public static final int MAX_DETAIL_LENGTH = 200;

    private final String label;

    CancellationReason(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean requiresDetail() {
        return this == OTRO;
    }

    /** Acepta el codigo (VIAJE) o la etiqueta (Viaje), sin importar mayusculas. */
    public static CancellationReason from(String value) {
        String text = value == null ? "" : value.trim();
        return Arrays.stream(values())
                .filter(reason -> reason.name().equalsIgnoreCase(text) || reason.label.equalsIgnoreCase(text))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Selecciona el motivo de la cancelación de la lista: Viaje, Salud, Trabajo u Otro."));
    }

    /** Texto que se guarda en la cita: la etiqueta, o "Otro: ..." con lo que escribio la persona. */
    public String describe(String detail) {
        if (!requiresDetail()) {
            return label;
        }
        String text = detail == null ? "" : detail.trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Si eliges «Otro» debes escribir el motivo de la cancelación.");
        }
        if (text.length() > MAX_DETAIL_LENGTH) {
            throw new IllegalArgumentException("El motivo no debe exceder " + MAX_DETAIL_LENGTH + " caracteres.");
        }
        return label + ": " + text;
    }
}
