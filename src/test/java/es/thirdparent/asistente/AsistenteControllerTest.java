package es.thirdparent.asistente;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.asistente.controller.AsistenteController;
import es.thirdparent.asistente.dto.CosaRevision;
import es.thirdparent.asistente.dto.Opcion;
import es.thirdparent.asistente.dto.Turno;
import es.thirdparent.asistente.model.Pregunta;
import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.hijos.dto.HijoVista;

/** Spec asistente, «Sin clave de IA», «Respuesta con botón» y la revisión; acceso y CSRF de la spec acceso. */
@WebMvcTest(AsistenteController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class})
class AsistenteControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AsistenteService asistente;

    @BeforeEach
    void disponible() {
        when(asistente.disponible()).thenReturn(true);
    }

    /** Spec asistente, «Sin clave de IA»: sin clave, las direcciones del asistente no atienden. */
    @Test
    void sinClaveDeIaNoAtiende() throws Exception {
        when(asistente.disponible()).thenReturn(false);
        mvc.perform(post("/asistente/frase").with(sesion()).with(csrf()).param("texto", "tutoría el jueves"))
                .andExpect(status().isNotFound());
        verify(asistente, never()).frase(any(), any());
    }

    /** Spec acceso: escribir exige CSRF y sesión. */
    @Test
    void exigeCsrfYSesion() throws Exception {
        mvc.perform(post("/asistente/frase").with(sesion()).param("texto", "hola")).andExpect(status().isForbidden());
        mvc.perform(post("/asistente/frase").with(csrf()).param("texto", "hola"))
                .andExpect(status().is3xxRedirection());
        verify(asistente, never()).frase(any(), any());
    }

    /** Una pregunta sale con sus respuestas rápidas, escapada por el servidor. */
    @Test
    void preguntaConRespuestasRapidas() throws Exception {
        when(asistente.frase(FAMILIA, "llevar 3 euros el viernes")).thenReturn(Turno.preguntar(
                List.of("¿Para quién es?"), Pregunta.HIJOS,
                List.of(new Opcion("Lucía", "5", "coral"), new Opcion("<b>Toda</b> la familia", "familia"))));

        mvc.perform(post("/asistente/frase").with(sesion()).with(csrf()).param("texto", "llevar 3 euros el viernes"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("¿Para quién es?")))
                .andExpect(content().string(containsString("data-campo=\"HIJOS\"")))
                .andExpect(content().string(containsString("data-valor=\"5\"")))
                .andExpect(content().string(containsString("&lt;b&gt;Toda&lt;/b&gt; la familia")))
                .andExpect(content().string(not(containsString("<b>Toda"))));
    }

    /** Spec asistente, «Respuesta con botón». */
    @Test
    void respuestaConBoton() throws Exception {
        when(asistente.responder(FAMILIA, Pregunta.HIJOS, "5")).thenReturn(Turno.decir("Vale."));
        mvc.perform(post("/asistente/respuesta").with(sesion()).with(csrf()).param("campo", "HIJOS")
                        .param("valor", "5"))
                .andExpect(status().isOk());
        verify(asistente).responder(FAMILIA, Pregunta.HIJOS, "5");
    }

    /** Spec asistente, «Revisión antes de apuntar»: qué, tipo, día, hora y para quién, con Apuntar y Descartar. */
    @Test
    void revisionConSusBotones() throws Exception {
        when(asistente.apuntar(eq(FAMILIA))).thenReturn(Turno.revisar(List.of(
                new CosaRevision(true, "Tutoría", "Cole", "jueves 10 de diciembre", "17:00",
                        List.of(new HijoVista(5L, "Lucía", "coral"))),
                new CosaRevision(false, "Llevar el cuaderno firmado", "Trámite", "Antes del jueves 10 de diciembre",
                        null, List.of(new HijoVista(5L, "Lucía", "coral"))))));

        mvc.perform(post("/asistente/apuntar").with(sesion()).with(csrf()))
                .andExpect(content().string(containsString("Revisa antes de apuntar")))
                .andExpect(content().string(containsString("data-cambiar=\"FECHA\"")))
                .andExpect(content().string(containsString("data-cambiar=\"HORA\"")))
                .andExpect(content().string(containsString("data-cambiar=\"HIJOS\"")))
                .andExpect(content().string(containsString("Lo que hay que preparar para ello")))
                .andExpect(content().string(containsString("data-accion=\"apuntar\"")))
                .andExpect(content().string(containsString("data-accion=\"descartar\"")));
    }

    /** Spec asistente, «Tutoría apuntada»: confirma con enlace a sus días. */
    @Test
    void apuntadoConEnlace() throws Exception {
        when(asistente.apuntar(FAMILIA)).thenReturn(Turno.hecho("Tutoría, jueves 10 de diciembre.", "/familia"));
        mvc.perform(post("/asistente/apuntar").with(sesion()).with(csrf()))
                .andExpect(content().string(containsString("Apuntado.")))
                .andExpect(content().string(containsString("href=\"/familia\"")));
    }

    /** «Abrir en el formulario» lleva al de la agenda o al de lo que hay que preparar. */
    @Test
    void formularioRelleno() throws Exception {
        mvc.perform(get("/asistente/formulario").with(sesion())).andExpect(redirectedUrl("/agenda/nueva?asistente=true"));
        when(asistente.esPendiente(FAMILIA)).thenReturn(true);
        mvc.perform(get("/asistente/formulario").with(sesion()))
                .andExpect(redirectedUrl("/pendientes/nuevo?asistente=true"));
    }
}
