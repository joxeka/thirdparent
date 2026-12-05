package es.thirdparent.home;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.home.controller.HomeController;

/** Spec portada: la portada pública y su contenido. */
@WebMvcTest(HomeController.class)
@Import(SeguridadConfig.class)
class PortadaTest {

    @Autowired
    private MockMvc mvc;

    /** Spec portada, «Visitante sin sesión». */
    @Test
    void visitanteSinSesionVeLaPortada() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(containsString("<html lang=\"es\"")))
                .andExpect(content().string(containsString("Un tercer par de manos para criar.")))
                .andExpect(content().string(containsString("Crear mi familia")));
    }

    /** Spec portada, «Sin JavaScript»: las cinco etapas están en el HTML y ninguna oculta. */
    @Test
    void sinJavaScriptSeVenLasCincoEtapas() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("Preparar la llegada")))
                .andExpect(content().string(containsString("Los primeros años")))
                .andExpect(content().string(containsString("Empieza el cole")))
                .andExpect(content().string(containsString("Primaria")))
                .andExpect(content().string(containsString("<h3>Adolescencia</h3>")))
                .andExpect(content().string(containsString("role=\"tablist\" aria-label=\"Etapas\" hidden")))
                .andExpect(content().string(not(containsString("class=\"etapa\" id=\"etapa-1\" hidden"))));
    }

    /** Spec portada, «Agenda de ejemplo»: se parece a la agenda real, con sus dos carriles. */
    @Test
    void elEjemploEsUnaAgendaConSusDosCarriles() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("aria-label=\"Ejemplo de la agenda de una familia en ThirdParent\"")))
                .andExpect(content().string(containsString("<span>Lo que pasa</span><span>Lo que hay que preparar</span>")))
                .andExpect(content().string(containsString("class=\"evento\" data-color=\"coral\"")))
                .andExpect(content().string(containsString("class=\"tarea\" data-color=\"azul\"")))
                .andExpect(content().string(containsString("Comida del cole")));
    }

    /** Spec portada, «Ejemplo con lector de pantalla». */
    @Test
    void laAgendaDeEjemploAvisaDeQueEsInventada() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("Ejemplo ilustrativo con datos inventados.")));
    }

    /** Spec portada, «Sección de privacidad». */
    @Test
    void muestraLaSeccionDePrivacidad() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("Los datos de tus hijos son tuyos.")));
    }
}
