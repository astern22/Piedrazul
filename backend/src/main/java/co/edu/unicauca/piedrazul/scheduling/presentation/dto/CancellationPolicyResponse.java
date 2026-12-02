package co.edu.unicauca.piedrazul.scheduling.presentation.dto;

import co.edu.unicauca.piedrazul.appointments.domain.CancellationPolicy;
import co.edu.unicauca.piedrazul.appointments.domain.CancellationReason;

import java.util.Arrays;
import java.util.List;

/** Plazo de cancelacion vigente y la lista de motivos que muestra el formulario (CR-01). */
public record CancellationPolicyResponse(int minNoticeHours, List<Reason> reasons) {

    public record Reason(String code, String label, boolean requiresDetail) {
    }

    public static CancellationPolicyResponse from(CancellationPolicy policy) {
        return new CancellationPolicyResponse(
                policy.minNoticeHours(),
                Arrays.stream(CancellationReason.values())
                        .map(reason -> new Reason(reason.name(), reason.label(), reason.requiresDetail()))
                        .toList());
    }
}
