package co.edu.unicauca.piedrazul.appointments.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** CR-01: la regla de cancelacion depende del plazo configurado, no de un valor quemado. */
class CancellationPolicyTest {

    /** La cita empieza el lunes 14 de diciembre de 2026 a las 09:00. */
    private static final LocalDateTime APPOINTMENT = LocalDateTime.of(2026, 12, 14, 9, 0);

    @ParameterizedTest(name = "plazo {0} h, faltan {1} h -> permitido: {2}")
    @CsvSource({
            "48, 72, true",
            "48, 48, true",
            "48, 47, false",
            "24, 30, true",
            "24, 23, false",
            "12, 13, true",
            "12, 11, false",
            "1, 1, true",
            "72, 71, false",
            "168, 200, true"
    })
    void allowsCancellationOnlyWithTheConfiguredNotice(int noticeHours, int hoursLeft, boolean expected) {
        CancellationPolicy policy = CancellationPolicy.ofHours(noticeHours);

        assertEquals(expected, policy.allows(APPOINTMENT, APPOINTMENT.minusHours(hoursLeft)));
    }

    @Test
    void defaultIs48Hours() {
        assertEquals(48, CancellationPolicy.defaultPolicy().minNoticeHours());
    }

    @Test
    void rejectionMessageShowsTheCurrentDeadline() {
        CancellationPolicy policy = CancellationPolicy.ofHours(24);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> policy.ensureAllows(APPOINTMENT, APPOINTMENT.minusHours(10)));

        assertTrue(ex.getMessage().contains("al menos 24 horas"), ex.getMessage());
        assertTrue(ex.getMessage().contains("faltan 10 horas"), ex.getMessage());
    }

    @ParameterizedTest
    @CsvSource({"0", "-5", "721"})
    void outOfRangeNoticeIsRejected(int hours) {
        assertThrows(IllegalArgumentException.class, () -> CancellationPolicy.ofHours(hours));
    }

    @Test
    void nullNoticeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CancellationPolicy.ofHours(null));
    }

    @ParameterizedTest
    @CsvSource({"VIAJE, Viaje", "salud, Salud", "Trabajo, Trabajo", "otro, Otro"})
    void reasonsComeFromTheList(String input, String label) {
        assertEquals(label, CancellationReason.from(input).label());
    }

    @Test
    void reasonOutsideTheListIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CancellationReason.from("Me dio pereza"));
        assertThrows(IllegalArgumentException.class, () -> CancellationReason.from(null));
    }

    @Test
    void onlyOtherRequiresTheWrittenReason() {
        assertEquals("Salud", CancellationReason.SALUD.describe(null));
        assertEquals("Otro: Calamidad", CancellationReason.OTRO.describe(" Calamidad "));
        assertThrows(IllegalArgumentException.class, () -> CancellationReason.OTRO.describe(""));
        assertThrows(IllegalArgumentException.class, () -> CancellationReason.OTRO.describe("x".repeat(201)));
    }
}
