package co.edu.unicauca.piedrazul.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifica la regla de dependencias de la arquitectura hexagonal leyendo los imports del
 * codigo fuente:
 * <ul>
 *   <li>el dominio no depende de frameworks ni de las capas externas;</li>
 *   <li>la aplicacion (casos de uso y puertos) no depende de la infraestructura ni de
 *       tecnologias concretas (JPA, web, seguridad, clientes HTTP).</li>
 * </ul>
 */
class HexagonalArchitectureTest {

    private static final Path SOURCES = Paths.get("src", "main", "java", "co", "edu", "unicauca", "piedrazul");

    @Test
    void domainDoesNotDependOnFrameworksOrOuterLayers() throws IOException {
        List<String> violations = findViolations("/domain/", List.of(
                "import org.springframework",
                "import jakarta.",
                "import com.fasterxml",
                ".application.",
                ".infrastructure."));

        assertTrue(violations.isEmpty(), "El dominio tiene dependencias prohibidas:\n" + String.join("\n", violations));
    }

    @Test
    void applicationDoesNotDependOnInfrastructure() throws IOException {
        List<String> violations = findViolations("/application/", List.of(
                ".infrastructure.",
                "import jakarta.persistence",
                "import org.springframework.data",
                "import org.springframework.web",
                "import org.springframework.http",
                "import org.springframework.security"));

        assertTrue(violations.isEmpty(), "La aplicacion depende de la infraestructura:\n" + String.join("\n", violations));
    }

    @Test
    void everyModuleHasThePortsAndAdapters() {
        for (String module : List.of("appointments", "patients", "professionals", "scheduling", "users")) {
            Path base = SOURCES.resolve(module);
            assertTrue(Files.isDirectory(base.resolve("domain/model")), module + ": falta domain/model");
            assertTrue(Files.isDirectory(base.resolve("application/port/in")), module + ": falta port/in");
            assertTrue(Files.isDirectory(base.resolve("application/port/out")), module + ": falta port/out");
            assertTrue(Files.isDirectory(base.resolve("infrastructure/adapter/in/web")), module + ": falta adaptador web");
            assertTrue(Files.isDirectory(base.resolve("infrastructure/adapter/out/persistence")),
                    module + ": falta adaptador de persistencia");
        }
    }

    private List<String> findViolations(String layerFragment, List<String> forbidden) throws IOException {
        assertTrue(Files.isDirectory(SOURCES), "No se encontro el codigo fuente en " + SOURCES.toAbsolutePath());
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            List<Path> layerFiles = files
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> path.toString().replace('\\', '/').contains(layerFragment))
                    .toList();
            assertFalse(layerFiles.isEmpty(), "No hay archivos en la capa " + layerFragment);

            for (Path file : layerFiles) {
                for (String line : Files.readAllLines(file)) {
                    String trimmed = line.trim();
                    if (!trimmed.startsWith("import ")) {
                        continue;
                    }
                    for (String rule : forbidden) {
                        if (trimmed.contains(rule)) {
                            violations.add(SOURCES.relativize(file) + " -> " + trimmed);
                        }
                    }
                }
            }
        }
        return violations;
    }
}
