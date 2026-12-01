package co.edu.unicauca.piedrazul.scheduling.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;

/**
 * Parametros globales del sistema (tabla system_settings).
 * Por ahora guarda la ventana de agendamiento: cuantas semanas hacia adelante
 * se habilitan las citas.
 */
@Entity
@Table(name = "system_settings")
public class SystemSettingsEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_window_weeks", nullable = false)
    private Integer bookingWindowWeeks;

    public SystemSettingsEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getBookingWindowWeeks() {
        return bookingWindowWeeks;
    }

    public void setBookingWindowWeeks(Integer bookingWindowWeeks) {
        this.bookingWindowWeeks = bookingWindowWeeks;
    }
}
