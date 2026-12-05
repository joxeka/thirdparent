package es.thirdparent.familia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.model.Agenda;
import es.thirdparent.agenda.repository.AgendaRepository;
import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.cuentas.repository.UsuarioRepository;
import es.thirdparent.hijos.model.Hijo;
import es.thirdparent.hijos.repository.HijoRepository;
import es.thirdparent.pendientes.model.Pendiente;
import es.thirdparent.pendientes.repository.PendienteRepository;

/**
 * Spec acceso, «Pendiente de otra familia»; spec hijos, «Cosa compartida»; spec panel-familia, «Importante resuelto»,
 * de punta a punta contra PostgreSQL con dos familias. Necesita DB_URL apuntando a
 * una base de datos de pruebas cuyo nombre acabe en «_test»; cada prueba deshace sus cambios.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PanelFamiliaIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private HijoRepository hijos;

    @Autowired
    private AgendaRepository agenda;

    @Autowired
    private PendienteRepository pendientes;

    @Autowired
    private EntityManager em;

    private final LocalDate hoy = LocalDate.now(RelojConfig.ZONA);

    @BeforeAll
    static void soloContraUnaBaseDeDatosDePruebas() {
        assertThat(System.getenv("DB_URL"))
                .as("DB_URL debe apuntar a una base de datos de pruebas (…_test), nunca a desarrollo ni producción")
                .isNotNull()
                .endsWith("_test");
    }

    private MockHttpSession familia(String nombre, String correo) throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/registro").session(sesion).with(csrf())
                        .param("nombre", nombre).param("correo", correo)
                        .param("contrasena", "una-clave-larga").param("aceptaPrivacidad", "true"))
                .andExpect(status().is3xxRedirection());
        return sesion;
    }

    private Long familiaDe(String correo) {
        return usuarios.findByCorreo(correo).orElseThrow().getFamilia().getId();
    }

    private Long hijo(MockHttpSession sesion, String correo, String nombre, String nacimiento, String color)
            throws Exception {
        mvc.perform(post("/hijos").session(sesion).with(csrf())
                        .param("nombre", nombre).param("fechaNacimiento", nacimiento).param("color", color))
                .andExpect(status().is3xxRedirection());
        return hijos.findByFamiliaIdOrderByFechaNacimientoAscIdAsc(familiaDe(correo)).stream()
                .filter(h -> h.getNombre().equals(nombre)).findFirst().orElseThrow().getId();
    }

    private Pendiente pendienteLlamado(String correo, String titulo) {
        return pendientes.findByFamiliaIdAndHechoFalseOrderByFechaLimiteAscIdAsc(familiaDe(correo)).stream()
                .filter(p -> p.getTitulo().equals(titulo)).findFirst().orElseThrow();
    }

    /** Spec acceso, «Pendiente de otra familia». */
    @Test
    void unaFamiliaNoVeNiCambiaLosPendientesDeOtra() throws Exception {
        MockHttpSession ana = familia("Ana", "ana@ejemplo.es");
        MockHttpSession bea = familia("Bea", "bea@ejemplo.es");
        mvc.perform(post("/pendientes").session(ana).with(csrf())
                        .param("titulo", "Pagar el comedor").param("tipo", "PAGO").param("fechaLimite", hoy.toString()))
                .andExpect(status().is3xxRedirection());
        Long id = pendienteLlamado("ana@ejemplo.es", "Pagar el comedor").getId();

        mvc.perform(get("/pendientes/" + id + "/editar").session(bea)).andExpect(status().isNotFound());
        mvc.perform(post("/pendientes/" + id).session(bea).with(csrf())
                        .param("titulo", "Cambiado").param("tipo", "PAGO").param("fechaLimite", hoy.toString()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/pendientes/" + id + "/hecho").session(bea).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(get("/pendientes").session(bea)).andExpect(content().string(not(containsString("Pagar el comedor"))));

        em.flush();
        em.clear();
        Pendiente p = pendientes.findById(id).orElseThrow();
        assertThat(p.getTitulo()).isEqualTo("Pagar el comedor");
        assertThat(p.isHecho()).isFalse();
    }

    /** Spec hijos, «Cosa compartida». */
    @Test
    void alDarDeBajaAMarioElCumpleanosCompartidoSigueParaLucia() throws Exception {
        MockHttpSession ana = familia("Ana", "ana@ejemplo.es");
        Long mario = hijo(ana, "ana@ejemplo.es", "Mario", "2017-05-10", "AZUL");
        Long lucia = hijo(ana, "ana@ejemplo.es", "Lucía", "2020-03-03", "CORAL");
        mvc.perform(post("/agenda").session(ana).with(csrf()).param("titulo", "Cumpleaños de Hugo").param("tipo", "CUMPLEANOS")
                        .param("fecha", hoy.toString()).param("hijos", mario.toString()).param("hijos", lucia.toString()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/agenda").session(ana).with(csrf()).param("titulo", "Natación").param("tipo", "EXTRAESCOLAR")
                        .param("fecha", hoy.toString()).param("hijos", mario.toString()))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/hijos/" + mario + "/baja").session(ana))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<strong>1 cosa</strong>")));
        mvc.perform(post("/hijos/" + mario + "/baja").session(ana).with(csrf())).andExpect(status().is3xxRedirection());

        em.flush();
        em.clear();
        Long familia = familiaDe("ana@ejemplo.es");
        List<Agenda> quedan = agenda.enRango(familia, hoy, hoy);
        assertThat(quedan).extracting(Agenda::getTitulo).containsExactly("Cumpleaños de Hugo");
        assertThat(quedan.getFirst().getHijos()).extracting(Hijo::getNombre).containsExactly("Lucía");
        assertThat(hijos.findById(mario)).isEmpty();
    }

    /** Spec panel-familia, «Importante resuelto»: marcado como hecho en el inicio, sale de Importante y de Hoy. */
    @Test
    void unPendienteImportanteHechoDesdeElInicioDejaDeSalirEnImportanteYEnHoy() throws Exception {
        MockHttpSession ana = familia("Ana", "ana@ejemplo.es");
        Long lucia = hijo(ana, "ana@ejemplo.es", "Lucía", "2020-03-03", "CORAL");
        mvc.perform(post("/pendientes").session(ana).with(csrf()).param("titulo", "Comprar disfraz de pastor")
                        .param("tipo", "DISFRAZ").param("fechaLimite", hoy.toString()).param("hijos", lucia.toString()))
                .andExpect(status().is3xxRedirection());
        Long id = pendienteLlamado("ana@ejemplo.es", "Comprar disfraz de pastor").getId();
        mvc.perform(post("/pendientes/" + id + "/importante").session(ana).with(csrf()).param("volver", "/familia"))
                .andExpect(status().is3xxRedirection());

        String antes = mvc.perform(get("/familia").session(ana)).andReturn().getResponse().getContentAsString();
        assertThat(antes.split(">Comprar disfraz de pastor<", -1)).as("Importante y Hoy").hasSize(3);

        mvc.perform(post("/pendientes/" + id + "/hecho").session(ana).with(csrf()).param("volver", "/familia"))
                .andExpect(status().is3xxRedirection());

        String despues = mvc.perform(get("/familia").session(ana)).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString();
        assertThat(despues).contains("saldrá aquí hasta que lo resuelvas");
        // Solo queda entre lo ya preparado, plegado al final.
        assertThat(despues.split(">Comprar disfraz de pastor<", -1)).hasSize(2);
        assertThat(despues.substring(despues.indexOf("class=\"hechos\""))).contains(">Comprar disfraz de pastor<");
    }
}
