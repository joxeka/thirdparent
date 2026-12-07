package es.thirdparent.correo;

import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.correo.controller.CorreoController;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.correo.service.LecturaCorreoService;

/** Spec conectores, «Correo como sección», «Dirección antigua del correo» y «Solo con sesión». */
@WebMvcTest(CorreoController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class})
class ConectoresTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CorreoService correoService;

    @MockitoBean
    private LecturaCorreoService lectura;

    /** Spec conectores, «Correo como sección». */
    @Test
    void laPaginaSeLlamaConectoresYElCorreoEsUnaSeccion() throws Exception {
        when(correoService.disponible()).thenReturn(true);

        String html = mvc.perform(get("/conectores").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<h1>Conectores</h1>")))
                .andExpect(content().string(containsString(
                        "<a href=\"/conectores\" aria-current=\"page\">Conectores</a>")))
                .andExpect(content().string(not(containsString(">Correo</a>"))))
                .andReturn().getResponse().getContentAsString();

        int seccion = html.indexOf("<section class=\"conectores__seccion correo\" id=\"correo\"");
        int titulo = html.indexOf("<h2 id=\"correo-titulo\">Correo</h2>");
        int formulario = html.indexOf("action=\"/correo/conectar\"");
        org.assertj.core.api.Assertions.assertThat(seccion).isPositive().isLessThan(titulo);
        org.assertj.core.api.Assertions.assertThat(titulo).isLessThan(formulario);
    }

    /** Spec conectores, «Dirección antigua del correo». */
    @Test
    void laDireccionAntiguaLlevaAConectores() throws Exception {
        mvc.perform(get("/correo").with(sesion())).andExpect(redirectedUrl("/conectores"));
    }

    /** Spec conectores, «Solo con sesión». */
    @Test
    void sinSesionPideEntrar() throws Exception {
        mvc.perform(get("/conectores")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
