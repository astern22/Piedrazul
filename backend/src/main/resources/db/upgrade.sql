-- Cambios de esquema idempotentes para bases que ya existen (volumen de Docker o Render).
-- Spring Boot lo ejecuta al arrancar, antes de que Hibernate valide las entidades.
-- En una base nueva postgres-init/init.sql ya trae la columna.

-- CR-01: plazo minimo de cancelacion configurable (48 horas por defecto)
ALTER TABLE piedrazul.system_settings
    ADD COLUMN IF NOT EXISTS cancellation_notice_hours INTEGER NOT NULL DEFAULT 48;
