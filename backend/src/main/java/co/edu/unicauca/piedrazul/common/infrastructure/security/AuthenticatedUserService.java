package co.edu.unicauca.piedrazul.common.infrastructure.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Adaptador de infraestructura que lee el usuario de la sesion desde el contexto de
 * seguridad de Spring (token de Keycloak). Lo usan los controladores para pasar la
 * identidad a los casos de uso, que asi no dependen de Spring Security.
 */
@Service
public class AuthenticatedUserService {

    /** Id de Keycloak ({@code sub}) si la sesion viene de un JWT. */
    public Optional<String> findKeycloakUserId() {
        try {
            return Optional.ofNullable(getKeycloakUserId());
        } catch (IllegalStateException e) {
            return Optional.empty();
        }
    }

    public String getKeycloakUserId() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null) {
            throw new IllegalStateException("No hay un usuario autenticado");
        }

        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            return jwtAuth.getToken().getSubject();
        }

        if (authentication.getCredentials() instanceof Jwt jwt) {
            return jwt.getSubject();
        }

        throw new IllegalStateException("No hay un usuario autenticado mediante JWT");
    }

    public String getUsername() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null) {
            throw new IllegalStateException("No hay un usuario autenticado");
        }

        if (authentication.getPrincipal() instanceof String username && !username.isBlank()) {
            return username;
        }

        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            String username = jwtAuth.getToken().getClaimAsString("preferred_username");
            if (username != null && !username.isBlank()) {
                return username;
            }
            return jwtAuth.getToken().getSubject();
        }

        if (authentication.getCredentials() instanceof Jwt jwt) {
            String username = jwt.getClaimAsString("preferred_username");
            if (username != null && !username.isBlank()) {
                return username;
            }
            return jwt.getSubject();
        }

        return authentication.getName();
    }
}
