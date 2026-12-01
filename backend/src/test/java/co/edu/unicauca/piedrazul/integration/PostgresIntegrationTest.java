package co.edu.unicauca.piedrazul.integration;

import co.edu.unicauca.piedrazul.common.infrastructure.security.KeycloakJwtAuthenticationConverter;
import co.edu.unicauca.piedrazul.users.application.port.out.IdentityProviderPort;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/**
 * Base de las pruebas de integracion: levanta la aplicacion completa (controladores,
 * seguridad, casos de uso y adaptadores JPA) contra un PostgreSQL 16 real en un contenedor,
 * inicializado con el mismo script que usa docker compose ({@code postgres-init/init.sql}).
 * <p>
 * Solo Keycloak se reemplaza: el token se construye en la prueba y pasa por el mismo
 * {@link KeycloakJwtAuthenticationConverter} que en produccion, y la Admin API de Keycloak
 * ({@link IdentityProviderPort}) es un doble.
 * <p>
 * Las clases hijas deben llevar
 * {@code @EnabledIf("co.edu.unicauca.piedrazul.integration.PostgresIntegrationTest#dockerAvailable")}
 * para saltarse si el equipo no tiene Docker (en el CI siempre hay Docker).
 */
@SpringBootTest
public abstract class PostgresIntegrationTest {

    private static final Path INIT_SCRIPT = Paths.get("..", "postgres-init", "init.sql").toAbsolutePath().normalize();

    private static GenericContainer<?> postgres;

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    protected IdentityProviderPort identityProvider;

    protected MockMvc mockMvc;

    public static boolean dockerAvailable() {
        try {
            return Files.exists(INIT_SCRIPT) && DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable e) {
            return false;
        }
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        GenericContainer<?> db = startPostgres();
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://" + db.getHost() + ":"
                + db.getMappedPort(5432) + "/piedrazuldb?currentSchema=piedrazul");
        registry.add("spring.datasource.username", () -> "piedrazul_admin");
        registry.add("spring.datasource.password", () -> "Piedrazul123.");
        registry.add("spring.datasource.hikari.connection-timeout", () -> "10000");
        // validate: si una entidad JPA no coincide con el esquema real, el contexto no arranca
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> "piedrazul");
    }

    private static synchronized GenericContainer<?> startPostgres() {
        if (postgres == null) {
            GenericContainer<?> container = new GenericContainer<>(DockerImageName.parse("postgres:16"))
                    .withEnv("POSTGRES_DB", "piedrazuldb")
                    .withEnv("POSTGRES_USER", "postgres")
                    .withEnv("POSTGRES_PASSWORD", "postgres")
                    .withCopyFileToContainer(MountableFile.forHostPath(INIT_SCRIPT, 0644),
                            "/docker-entrypoint-initdb.d/01-init.sql")
                    .withExposedPorts(5432)
                    // Postgres se reinicia una vez tras ejecutar el script: se espera el segundo "ready"
                    .waitingFor(Wait.forLogMessage(".*database system is ready to accept connections.*\\s", 2)
                            .withStartupTimeout(Duration.ofSeconds(120)));
            container.start();
            postgres = container;
        }
        return postgres;
    }

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    /** Peticion autenticada como lo haria Keycloak: preferred_username y realm_access.roles. */
    protected static RequestPostProcessor as(String username, String role) {
        Jwt jwt = Jwt.withTokenValue("token-" + username)
                .header("alg", "RS256")
                .subject(username + "-keycloak-id")
                .claim("preferred_username", username)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        return authentication(new KeycloakJwtAuthenticationConverter().convert(jwt));
    }
}
