package es.thirdparent.correo;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.correo.controller.ReglasRemitenteController;
import es.thirdparent.correo.dto.ReglaForm;
import es.thirdparent.correo.service.ReglasRemitenteService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;

/**
 * Spec correo-del-cole, «Correos de la profesora de Mario» y «Borrar una regla» (las páginas); spec acceso, «Regla de
 * otra familia».
 */
@WebMvcTest(ReglasRemitenteController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class})
class ReglasRemitenteControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReglasRemitenteService reglas;

    @MockitoBean
    private HijosService hijosService;

    /** Spec correo-del-cole, «Correos de la profesora de Mario»: el formulario y lo que se guarda. */
    @Test
    void recordarDeQuienSonLosCorreosDeUnRemitente() throws Exception {
        when(reglas.formulario(FAMILIA, 9L)).thenReturn(new ReglaForm());
        when(reglas.remitenteDe(FAMILIA, 9L)).thenReturn("profe.mario@cole.es");
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(new HijoVista(6L, "Mario", "azul")));

        mvc.perform(get("/correo/9/regla").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("profe.mario@cole.es")))
                .andExpect(content().string(containsString("Toda la familia")));

        when(reglas.guardar(eq(FAMILIA), eq(9L), any())).thenReturn(true);
        mvc.perform(post("/correo/9/regla").with(sesion()).with(csrf()).param("hijos", "6"))
                .andExpect(redirectedUrl("/conectores"));
        verify(reglas).guardar(eq(FAMILIA), eq(9L), argThat(f -> f.getHijos().equals(List.of(6L)) && !f.isParaTodos()));
    }

    @Test
    void sinElegirANadieVuelveAlFormulario() throws Exception {
        when(reglas.guardar(eq(FAMILIA), eq(9L), any())).thenReturn(false);
        when(reglas.remitenteDe(FAMILIA, 9L)).thenReturn("profe.mario@cole.es");

        mvc.perform(post("/correo/9/regla").with(sesion()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Elige al menos un hijo o toda la familia.")));
    }

    /** Spec correo-del-cole, «Borrar una regla»; spec acceso, «Regla de otra familia». */
    @Test
    void borrarUnaReglaYSoloLaDeLaFamilia() throws Exception {
        mvc.perform(post("/correo/reglas/3/borrar").with(sesion()).with(csrf()))
                .andExpect(redirectedUrl("/familia/ajustes"));
        verify(reglas).borrar(FAMILIA, 3L);

        doThrow(new NoEncontradoException()).when(reglas).borrar(FAMILIA, 4L);
        mvc.perform(post("/correo/reglas/4/borrar").with(sesion()).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/correo/reglas/3/borrar").with(sesion())).andExpect(status().isForbidden());
    }
}
