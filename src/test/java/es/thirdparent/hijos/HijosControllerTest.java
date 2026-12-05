package es.thirdparent.hijos;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.comedor.dto.OpcionComedor;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.hijos.controller.HijosController;
import es.thirdparent.hijos.dto.HijoFicha;
import es.thirdparent.hijos.dto.HijoForm;
import es.thirdparent.hijos.model.ColorHijo;
import es.thirdparent.hijos.service.BajaHijoService;
import es.thirdparent.hijos.service.HijosService;

/**
 * Spec hijos, «Alta de un hijo», «Fecha de nacimiento futura», «Color de un hermano» y «Pistas de Lucía»: páginas de
 * hijos.
 */
@WebMvcTest(HijosController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class})
class HijosControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private HijosService hijosService;

    @MockitoBean
    private BajaHijoService bajaHijoService;

    @MockitoBean
    private ComedorService comedorService;

    @BeforeEach
    void comedorValido() {
        when(comedorService.valida(any(), any())).thenReturn(true);
    }

    /** Spec hijos, «Alta de un hijo». */
    @Test
    void altaDeLuciaConSuColor() throws Exception {
        mvc.perform(post("/hijos").with(sesion()).with(csrf())
                        .param("nombre", " Lucía ").param("fechaNacimiento", "2020-03-03").param("color", "CORAL"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/hijos"));
        verify(hijosService).crear(eq(FAMILIA), argThat(f -> f.getNombre().equals("Lucía")
                && f.getFechaNacimiento().equals(LocalDate.of(2020, 3, 3)) && f.getColor() == ColorHijo.CORAL));

        when(hijosService.listar(FAMILIA)).thenReturn(List.of(new HijoFicha(5L, "Lucía", LocalDate.of(2020, 3, 3), ColorHijo.CORAL, "6 años")));
        mvc.perform(get("/hijos").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-color=\"coral\"")))
                .andExpect(content().string(containsString("Lucía")));
    }

    /** Spec hijos, «Fecha de nacimiento futura». */
    @Test
    void fechaDeNacimientoFuturaVuelveAlFormulario() throws Exception {
        when(hijosService.coloresLibres(any(), any())).thenReturn(EnumSet.allOf(ColorHijo.class));

        mvc.perform(post("/hijos").with(sesion()).with(csrf())
                        .param("nombre", "Lucía").param("fechaNacimiento", "2099-01-01").param("color", "CORAL"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("hijo", "fechaNacimiento"))
                .andExpect(content().string(containsString("name=\"nombre\" value=\"Luc")));
        verify(hijosService, never()).crear(any(), any());
    }

    /** Spec hijos, «Color de un hermano». */
    @Test
    void elAzulDeMarioNoSePuedeElegirParaLucia() throws Exception {
        EnumSet<ColorHijo> libres = EnumSet.allOf(ColorHijo.class);
        libres.remove(ColorHijo.AZUL);
        when(hijosService.coloresLibres(FAMILIA, null)).thenReturn(libres);
        when(hijosService.colorPropuesto(FAMILIA)).thenReturn(ColorHijo.CORAL);

        mvc.perform(get("/hijos/nuevo").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(matchesPattern("(?s).*<input type=\"radio\"[^>]*value=\"AZUL\"[^>]*disabled.*")))
                .andExpect(content().string(matchesPattern("(?s).*<input type=\"radio\"[^>]*value=\"LILA\"(?![^>]*disabled)[^>]*>.*")));
    }

    @Test
    void sinCsrfNoSeGuarda() throws Exception {
        mvc.perform(post("/hijos").with(sesion())
                        .param("nombre", "Lucía").param("fechaNacimiento", "2020-03-03").param("color", "CORAL"))
                .andExpect(status().isForbidden());
        verify(hijosService, never()).crear(any(), any());
    }

    /** Spec hijos, «Pistas de Lucía»: se guardan las que se escriben, con el aviso de lo que se envía. */
    @Test
    void pistasDeLucia() throws Exception {
        es.thirdparent.hijos.dto.HijoForm actual = new es.thirdparent.hijos.dto.HijoForm();
        actual.setNombre("Lucía");
        actual.setFechaNacimiento(LocalDate.of(2020, 3, 3));
        actual.setColor(ColorHijo.CORAL);
        when(hijosService.formulario(FAMILIA, 5L)).thenReturn(actual);
        when(hijosService.coloresLibres(any(), any())).thenReturn(EnumSet.allOf(ColorHijo.class));
        mvc.perform(get("/hijos/5/editar").with(sesion()))
                .andExpect(content().string(containsString("Para reconocer sus correos")))
                .andExpect(content().string(containsString("no escribas datos sensibles")));

        mvc.perform(post("/hijos/5").with(sesion()).with(csrf())
                        .param("nombre", "Lucía").param("fechaNacimiento", "2020-03-03").param("color", "CORAL")
                        .param("curso", " 3º B de Primaria ").param("tutor", "Ana Ruiz").param("actividades", " ")
                        .param("otraPista", ""))
                .andExpect(status().is3xxRedirection());
        verify(hijosService).actualizar(eq(FAMILIA), eq(5L), argThat(f -> "3º B de Primaria".equals(f.getCurso())
                && "Ana Ruiz".equals(f.getTutor()) && f.getActividades() == null && f.getOtraPista() == null));
    }

    /** Spec comedor, «Menús distintos»: se elige el menú en la ficha y se guarda. */
    @Test
    void elMenuDelComedorSeEligeEnLaFicha() throws Exception {
        when(hijosService.formulario(FAMILIA, 2L)).thenReturn(new HijoForm());
        when(hijosService.coloresLibres(any(), any())).thenReturn(EnumSet.allOf(ColorHijo.class));
        when(comedorService.opcion(FAMILIA, 2L)).thenReturn("auto");
        when(comedorService.opciones(FAMILIA)).thenReturn(List.of(new OpcionComedor("auto", "El que mande el cole"),
                new OpcionComedor("11", "Menú «Sólido»"), new OpcionComedor("no", "No come en el cole")));

        mvc.perform(get("/hijos/2/editar").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Comida del cole")))
                .andExpect(content().string(containsString("value=\"11\">Menú «Sólido»")));

        mvc.perform(post("/hijos/2").with(sesion()).with(csrf()).param("nombre", "Antonio")
                        .param("fechaNacimiento", "2024-01-03").param("color", "AZUL").param("comedor", "11"))
                .andExpect(status().is3xxRedirection());
        verify(comedorService).elegir(FAMILIA, 2L, "11");
    }

    /** Spec comedor, «Menú de cada hijo»: un menú que no es de la familia vuelve al formulario. */
    @Test
    void unMenuAjenoVuelveAlFormulario() throws Exception {
        when(comedorService.valida(FAMILIA, "99")).thenReturn(false);
        when(hijosService.coloresLibres(any(), any())).thenReturn(EnumSet.allOf(ColorHijo.class));

        mvc.perform(post("/hijos/2").with(sesion()).with(csrf()).param("nombre", "Antonio")
                        .param("fechaNacimiento", "2024-01-03").param("color", "AZUL").param("comedor", "99"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("hijo", "comedor"));
        verify(hijosService, never()).actualizar(any(), any(), any());
        verify(comedorService, never()).elegir(any(), any(), any());
    }
}
