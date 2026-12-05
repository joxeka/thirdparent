package es.thirdparent.cuentas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.cuentas.model.Usuario;
import es.thirdparent.cuentas.repository.UsuarioRepository;

/**
 * Spec cuentas: registro e inicio de sesión de punta a punta contra PostgreSQL. Necesita DB_URL apuntando a una
 * base de datos de pruebas cuyo nombre acabe en «_test»; cada prueba deshace sus cambios.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CuentasIT {

    private static final String CLAVE = "una-clave-larga";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository usuarios;

    @BeforeAll
    static void soloContraUnaBaseDeDatosDePruebas() {
        String url = System.getenv("DB_URL");
        assertThat(url)
                .as("DB_URL debe apuntar a una base de datos de pruebas (…_test), nunca a desarrollo ni producción")
                .isNotNull()
                .endsWith("_test");
    }

    private MockHttpSession registrar(String nombre, String correo) throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/registro").session(sesion).with(csrf())
                        .param("nombre", nombre).param("correo", correo)
                        .param("contrasena", CLAVE).param("aceptaPrivacidad", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/familia"));
        return sesion;
    }

    /** Spec cuentas, «Registro correcto». */
    @Test
    void registroCorrectoEntraEnLaFamilia() throws Exception {
        MockHttpSession sesion = registrar("Ana", "ana@ejemplo.es");

        mvc.perform(get("/familia").session(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hola, <span>Ana</span>.")));
    }

    /** Spec cuentas, «Correo repetido con otras mayúsculas». */
    @Test
    void correoRepetidoNoCreaOtraCuenta() throws Exception {
        registrar("Ana", "ana@ejemplo.es");

        mvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Otra").param("correo", " Ana@Ejemplo.es ")
                        .param("contrasena", CLAVE).param("aceptaPrivacidad", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ya hay una cuenta con ese correo.")));
        assertThat(usuarios.findAll()).extracting(Usuario::getCorreo).containsExactly("ana@ejemplo.es");
    }

    /** Spec cuentas, «Contraseña no legible». */
    @Test
    void laContrasenaSeGuardaCifrada() throws Exception {
        registrar("Ana", "ana@ejemplo.es");

        Usuario guardado = usuarios.findByCorreo("ana@ejemplo.es").orElseThrow();
        assertThat(guardado.getContrasenaHash()).doesNotContain(CLAVE).startsWith("{bcrypt}");
        assertThat(guardado.getPrivacidadAceptadaEn()).isNotNull();
    }

    /** Spec cuentas, «Entrar con la cuenta». */
    @Test
    void entraConElCorreoEnMayusculas() throws Exception {
        registrar("Ana", "ana@ejemplo.es");

        mvc.perform(formLogin("/login").userParameter("correo").passwordParam("contrasena")
                        .user("ANA@ejemplo.es").password(CLAVE))
                .andExpect(authenticated())
                .andExpect(redirectedUrl("/familia"));
    }

    /** Spec cuentas, «Credenciales erróneas»: mismo destino si el correo no existe o la contraseña falla. */
    @Test
    void credencialesErroneasDanElMismoAviso() throws Exception {
        registrar("Ana", "ana@ejemplo.es");

        mvc.perform(formLogin("/login").userParameter("correo").passwordParam("contrasena")
                        .user("ana@ejemplo.es").password("otra-clave-mala"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").userParameter("correo").passwordParam("contrasena")
                        .user("nadie@ejemplo.es").password(CLAVE))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    /** Spec cuentas, «Inicio y cierre de sesión»: salir lleva a la portada. */
    @Test
    void cerrarSesionLlevaALaPortada() throws Exception {
        MockHttpSession sesion = registrar("Ana", "ana@ejemplo.es");

        mvc.perform(post("/logout").session(sesion).with(csrf()))
                .andExpect(redirectedUrl("/"));
    }
}
