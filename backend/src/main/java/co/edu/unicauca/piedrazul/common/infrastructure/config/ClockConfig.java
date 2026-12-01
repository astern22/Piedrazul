package co.edu.unicauca.piedrazul.common.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Reloj del sistema en la zona horaria de Piedrazul. Los casos de uso lo reciben por
 * constructor (en lugar de llamar a LocalDate.now()), asi que:
 * <ul>
 *   <li>"hoy" es el dia de Colombia aunque el contenedor/servidor este en UTC, y</li>
 *   <li>las pruebas pueden fijar la fecha con {@code Clock.fixed(...)}.</li>
 * </ul>
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${app.time-zone:America/Bogota}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }
}
