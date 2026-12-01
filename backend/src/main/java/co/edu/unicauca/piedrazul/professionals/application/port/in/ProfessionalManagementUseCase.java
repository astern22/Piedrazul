package co.edu.unicauca.piedrazul.professionals.application.port.in;

/** Alta y configuracion de profesionales (solo administrador). */
public interface ProfessionalManagementUseCase {

    /** Registra como profesional a un usuario que ya existe. */
    ProfessionalView create(CreateProfessionalCommand command);

    /** Crea la cuenta (rol PROFESSIONAL en Keycloak) y el profesional en un solo paso. */
    ProfessionalView register(RegisterProfessionalCommand command);

    ProfessionalView updateAppointmentInterval(Long id, Integer minutes);
}
