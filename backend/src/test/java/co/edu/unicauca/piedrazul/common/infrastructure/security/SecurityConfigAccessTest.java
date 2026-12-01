package co.edu.unicauca.piedrazul.common.infrastructure.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Regresion de las reglas de autorizacion de SecurityConfig. No hay controladores en el
 * contexto: una peticion autorizada responde 404 y una rechazada 401 o 403.
 */
class SecurityConfigAccessTest {

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import(SecurityConfig.class)
    static class TestConfig {
    }

    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    private int status(HttpMethod method, String url, String role) throws Exception {
        var builder = request(method, url);
        if (role != null) {
            builder.with(user("prueba").roles(role));
        }
        return mvc.perform(builder).andReturn().getResponse().getStatus();
    }

    @Test
    void nonAdminCannotWriteCatalogs() throws Exception {
        for (String role : new String[] { "PATIENT", "PROFESSIONAL", "SCHEDULER" }) {
            assertEquals(403, status(HttpMethod.POST, "/api/professionals", role));
            assertEquals(403, status(HttpMethod.POST, "/api/professionals/register", role));
            assertEquals(403, status(HttpMethod.POST, "/api/specialties", role));
            assertEquals(403, status(HttpMethod.DELETE, "/api/specialties/1", role));
            assertEquals(403, status(HttpMethod.PUT, "/api/professionals/1", role));
        }
    }

    @Test
    void adminPassesAuthorization() throws Exception {
        int result = status(HttpMethod.POST, "/api/professionals/register", "ADMIN");
        assertNotEquals(401, result);
        assertNotEquals(403, result);
    }

    @Test
    void anonymousIsRejectedExceptHealth() throws Exception {
        assertEquals(401, status(HttpMethod.POST, "/api/specialties", null));
        assertNotEquals(401, status(HttpMethod.GET, "/actuator/health", null));
    }
}
