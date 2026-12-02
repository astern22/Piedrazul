package co.edu.unicauca.piedrazul.appointments.presentation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * Justificacion de la cancelacion (CR-01).
 * reason: codigo de la lista (VIAJE, SALUD, TRABAJO u OTRO).
 * detail: texto libre, obligatorio cuando el motivo es OTRO.
 */
public class CancelAppointmentRequest {

    @JsonAlias({"motivo", "cancellationReason", "justificacion"})
    private String reason;

    @JsonAlias({"detalle", "otherReason"})
    private String detail;

    public CancelAppointmentRequest() {
    }

    public CancelAppointmentRequest(String reason) {
        this.reason = reason;
    }

    public CancelAppointmentRequest(String reason, String detail) {
        this.reason = reason;
        this.detail = detail;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }
}
