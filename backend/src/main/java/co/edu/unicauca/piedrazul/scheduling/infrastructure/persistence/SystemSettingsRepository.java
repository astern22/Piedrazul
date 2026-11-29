package co.edu.unicauca.piedrazul.scheduling.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SystemSettingsRepository extends JpaRepository<SystemSettingsEntity, Long> {

    /** La tabla guarda una sola fila de parametros; se toma la primera. */
    Optional<SystemSettingsEntity> findFirstByOrderByIdAsc();
}
