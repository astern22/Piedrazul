package co.edu.unicauca.piedrazul.users.domain.model;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Perfil local de un usuario. Las credenciales viven solo en el proveedor de identidad
 * (Keycloak); aqui se guardan los datos de negocio y el enlace con la cuenta externa.
 */
public class User {

    private Long id;
    private String username;
    private String fullName;
    private String email;
    private boolean enabled;
    private String keycloakUserId;
    private final Set<RoleName> roles = new LinkedHashSet<>();

    public User(Long id, String username, String fullName, String email, boolean enabled,
                String keycloakUserId, Set<RoleName> roles) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.enabled = enabled;
        this.keycloakUserId = keycloakUserId;
        if (roles != null) {
            this.roles.addAll(roles);
        }
    }

    /** Fabrica para una cuenta nueva, ya creada en el proveedor de identidad. */
    public static User newAccount(String username, String fullName, String email,
                                  String keycloakUserId, RoleName role) {
        if (username == null || username.isBlank()) {
            throw new BusinessRuleException("El nombre de usuario es obligatorio");
        }
        if (email == null || email.isBlank()) {
            throw new BusinessRuleException("El correo electronico es obligatorio");
        }
        if (role == null) {
            throw new BusinessRuleException("El rol es obligatorio");
        }
        return new User(null, username.trim(), fullName == null ? null : fullName.trim(),
                email.trim(), true, keycloakUserId, Set.of(role));
    }

    /** Enlaza el perfil con la cuenta de Keycloak la primera vez que el usuario inicia sesion. */
    public boolean linkKeycloakAccount(String keycloakId) {
        if (keycloakId == null || keycloakId.isBlank() || keycloakUserId != null) {
            return false;
        }
        this.keycloakUserId = keycloakId;
        return true;
    }

    public boolean hasRole(RoleName role) {
        return roles.contains(role);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getKeycloakUserId() {
        return keycloakUserId;
    }

    public Set<RoleName> getRoles() {
        return Collections.unmodifiableSet(roles);
    }
}
