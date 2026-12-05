package es.thirdparent;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Reglas de configuración de AGENTS.md. Leen los ficheros como texto, sin levantar el contexto de Spring, así que
 * no necesitan base de datos.
 * Si una falla, no la relajes para que pase: corrige la configuración o acuerda antes el cambio de la regla.
 */
class ReglasConfiguracionTest {

    private static final Path RECURSOS = Path.of("src/main/resources");
    private static final Pattern DDL_AUTO = Pattern.compile("ddl-auto:\\s*(\\S+)");

    /** Hibernate solo valida el esquema; los cambios de esquema van siempre en una migración de Flyway. */
    @Test
    void ddlAutoSiempreEnValidate() throws IOException {
        for (Path fichero : ficherosDeConfiguracion()) {
            Matcher m = DDL_AUTO.matcher(Files.readString(fichero));
            while (m.find()) {
                assertThat(m.group(1))
                        .as("ddl-auto en %s", fichero.getFileName())
                        .isEqualTo("validate");
            }
        }
    }

    /** PostgreSQL es la base de datos real; ningún perfil de la aplicación la sustituye por H2. */
    @Test
    void ningunPerfilUsaH2() throws IOException {
        for (Path fichero : ficherosDeConfiguracion()) {
            assertThat(Files.readString(fichero))
                    .as("configuración %s", fichero.getFileName())
                    .doesNotContain("jdbc:h2");
        }
        assertThat(Files.readString(Path.of("build.gradle")))
                .as("dependencias de build.gradle")
                .doesNotContain("com.h2database");
    }

    /** Las vistas y estilos no usan un pipeline de Node en la raíz del proyecto. */
    @Test
    void sinPipelineDeNodeEnLaRaiz() {
        assertThat(Path.of("package.json")).doesNotExist();
    }

    private static List<Path> ficherosDeConfiguracion() throws IOException {
        try (Stream<Path> ficheros = Files.list(RECURSOS)) {
            List<Path> lista = ficheros
                    .filter(p -> p.getFileName().toString().matches("application.*\\.(ya?ml|properties)"))
                    .toList();
            assertThat(lista).as("ficheros de configuración").isNotEmpty();
            return lista;
        }
    }
}
