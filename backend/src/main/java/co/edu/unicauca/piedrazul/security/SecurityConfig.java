
package co.edu.unicauca.piedrazul.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Value("${app.cors.allowed-origins:http://localhost:3000,http://localhost:80,http://127.0.0.1:3000}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth

                        // Estado de salud
                        .requestMatchers("/actuator/health", "/actuator/health/**")
                        .permitAll()

                        // Registro de usuarios
                        .requestMatchers("/auth/**")
                        .permitAll()

                        // Usuarios: solo administradores
                        .requestMatchers("/api/users/**")
                        .hasRole("ADMIN")

                        // Configuración de parámetros
                        .requestMatchers(HttpMethod.PUT, "/api/settings/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/availability/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/availability/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/professionals/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/professionals/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/specialties/**")
                        .hasRole("ADMIN")

                        // Defensa en profundidad para catálogos
                        .requestMatchers(HttpMethod.PUT,
                                "/api/professionals/**",
                                "/api/specialties/**",
                                "/api/availability/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.DELETE,
                                "/api/professionals/**",
                                "/api/specialties/**",
                                "/api/availability/**",
                                "/api/settings/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PATCH,
                                "/api/specialties/**",
                                "/api/settings/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/api/settings/**")
                        .hasRole("ADMIN")

                        // Reportes estadísticos
                        .requestMatchers("/api/reports/**")
                        .hasAnyRole("ADMIN", "PROFESSIONAL")

                        // Pacientes
                        .requestMatchers(HttpMethod.GET, "/api/patients/me")
                        .authenticated()

                        .requestMatchers("/api/patients/**")
                        .hasAnyRole("ADMIN", "SCHEDULER", "PROFESSIONAL")

                        // Citas: operaciones de pacientes
                        .requestMatchers(HttpMethod.GET, "/api/appointments/me")
                        .hasRole("PATIENT")

                        .requestMatchers(HttpMethod.POST, "/api/appointments/create")
                        .hasAnyRole("PATIENT", "ADMIN", "SCHEDULER")

                        .requestMatchers("/api/appointments/me/cancel/*")
                        .hasRole("PATIENT")

                        // Reagendamiento de citas
                        .requestMatchers(HttpMethod.PATCH, "/api/appointments/*/reschedule")
                        .hasAnyRole("ADMIN", "SCHEDULER", "PROFESSIONAL")

                        // Modificación o cancelación administrativa
                        .requestMatchers(HttpMethod.PUT, "/api/appointments/**")
                        .hasAnyRole("ADMIN", "SCHEDULER")

                        .requestMatchers(HttpMethod.DELETE, "/api/appointments/**")
                        .hasAnyRole("ADMIN", "SCHEDULER")

                        // Historial de citas
                        .requestMatchers(HttpMethod.GET,
                                "/api/appointments/patient/document/*/history")
                        .hasAnyRole("ADMIN", "SCHEDULER", "PROFESSIONAL")

                        // Consultas generales de citas
                        .requestMatchers("/api/appointments/**")
                        .hasAnyRole("ADMIN", "SCHEDULER", "PROFESSIONAL")

                        .anyRequest()
                        .authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                new KeycloakJwtAuthenticationConverter())));

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(
                List.of("Authorization", "Content-Type", "Accept",
                        "X-Requested-With", "Origin"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${keycloak.issuer-uri:http://localhost:8081/realms/piedrazul}")
            String issuerUri,

            @Value("${keycloak.jwk-set-uri:http://localhost:8081/realms/piedrazul/protocol/openid-connect/certs}")
            String jwkSetUri) {

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();

        OAuth2TokenValidator<Jwt> validator =
                JwtValidators.createDefaultWithIssuer(issuerUri);

        decoder.setJwtValidator(validator);

        return decoder;
    }
}
