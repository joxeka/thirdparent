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

    /** Spec portada, «Agenda de ejemplo»: es el inicio real, con lo que hay que preparar arriba y la semana debajo. */
    @Test
    void elEjemploEsElInicioConLoQuePrepararYLaSemana() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("aria-label=\"Ejemplo del inicio de una familia en ThirdParent\"")))
                .andExpect(content().string(containsString("Lo que hay que preparar")))
                .andExpect(content().string(containsString("class=\"fila\" data-color=\"azul\"")))
                .andExpect(content().string(containsString("<strong>Hoy</strong><span>es el día</span>")))
                .andExpect(content().string(containsString("<span class=\"cita-de__que\">Excursión a la granja</span>")))
                .andExpect(content().string(containsString("Agenda <small>del 14 al 20 de diciembre</small>")))
                .andExpect(content().string(containsString("class=\"calendario__dias ejemplo__semana\"")))
                .andExpect(content().string(not(containsString("Lo que pasa"))));
    }

    /** Spec portada, «Ventana de ejemplo»: el disfraz abre una ventana con él a la izquierda y su función a la derecha. */
    @Test
    void elDisfrazAbreUnaVentanaDeEjemplo() throws Exception {
        String html = mvc.perform(get("/")).andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(html)
                .contains("data-ejemplo=\"ejemplo-detalle\" aria-haspopup=\"dialog\">Disfraz de pastor</button>")
                .containsSubsequence("<dialog class=\"det\" id=\"ejemplo-detalle\"", "Ejemplo con datos inventados.",
                        "id=\"ejemplo-detalle-titulo\">Disfraz de pastor<", "Material que comprar", "Es para",
                        "Función de Navidad", "data-cerrar>Cancelar</button>", "</dialog>")
                .contains("/js/detalle.js").contains("/css/detalle.css");
    }

    /** Spec panel-familia, «Cita de varios hijos», en el ejemplo de la portada. */
    @Test
    void elEjemploTieneUnaCitaDeLosDosEnRayas() throws Exception {
        String html = mvc.perform(get("/")).andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(html).containsSubsequence("class=\"cita-cal varios\"",
                "var(--hijo-azul-f) 0px 22px, var(--hijo-coral-f) 22px 44px", "Cumpleaños de Hugo", "Mario", "Lucía");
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
