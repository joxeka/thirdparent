package es.thirdparent.familia;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.agenda.dto.CitaDetalle;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.familia.controller.DetalleController;
import es.thirdparent.familia.service.DetalleService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.pendientes.dto.PendienteDetalle;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.dto.PendienteVista.MaterialVista;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec agenda, «Detalle en una ventana» («Editar y cancelar», «Lo de otra familia») y «Lo ligado, al lado» («Cita con
 * cosas que preparar», «Cosa que preparar ligada», «Sin nada ligado»): el contenido de la ventana, con su servicio de
 * verdad.
 */
@WebMvcTest(DetalleController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class, DetalleService.class})
class DetalleControllerTest {

    private static final LocalDate VIERNES = LocalDate.of(2026, 12, 18);
    private static final HijoVista LUCIA = new HijoVista(5L, "Lucía", "coral");
    private static final HijoVista MARIO = new HijoVista(6L, "Mario", "azul");

    private static final CitaDetalle FUNCION = new CitaDetalle(8L, "Función de Navidad", TipoAgenda.COLE, VIERNES,
            LocalTime.of(17, 30), LocalTime.of(19, 0), "En el salón de actos.", true, List.of(), null, List.of(LUCIA));
    private static final PendienteVista DISFRAZ = new PendienteVista(3L, "Disfraz de pastor", TipoPendiente.DISFRAZ,
            VIERNES, false, false, false, List.of(LUCIA),
            List.of(new MaterialVista(0, "Tela marrón", true), new MaterialVista(1, "Cuerda", false)),
            "Función de Navidad", 8L, VIERNES);
    private static final PendienteVista MERIENDA = new PendienteVista(4L, "Merienda para compartir",
            TipoPendiente.OTRO, VIERNES, true, false, false, List.of(LUCIA), List.of(), "Función de Navidad", 8L,
            VIERNES);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AgendaService agendaService;

    @MockitoBean
    private PendientesService pendientesService;

    private String html(String url) throws Exception {
        return mvc.perform(get(url).with(sesion())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    /** «Cita con cosas que preparar»: la cita a la izquierda y lo que hay que preparar, con su casilla, a la derecha. */
    @Test
    void citaConCosasQuePreparar() throws Exception {
        when(agendaService.detalle(FAMILIA, 8L)).thenReturn(FUNCION);
        when(pendientesService.deCita(FAMILIA, 8L)).thenReturn(List.of(DISFRAZ, MERIENDA));

        String html = html("/agenda/8/detalle");

        assertThat(html).doesNotContain("<html").doesNotContain("det__cuerpo--sola");
        assertThat(html).containsSubsequence("id=\"detalle-titulo\">Función de Navidad<", "Viernes 18 de diciembre",
                "dentro de 4 días", "17:30 – 19:00", "En el salón de actos.",
                "Lo que hay que preparar", "<span class=\"preparar__total\">1</span>",
                "aria-label=\"Marcar hecho: Disfraz de pastor\"", "data-detalle=\"/pendientes/3/detalle\"",
                "1 de 2 comprados", "aria-label=\"Deshacer: Merienda para compartir\"",
                "href=\"/pendientes/nuevo?agenda=8\"");
        // Las acciones de dentro vuelven a pintar la misma ventana.
        assertThat(html).contains("action=\"/pendientes/3/hecho\"").contains("value=\"/agenda/8/detalle\"")
                .contains("name=\"_csrf\"");
    }

    /** Spec panel-familia, «Cita de varios hijos»: la ficha de la ventana lleva el borde en rayas de los dos. */
    @Test
    void citaDeVariosHijos() throws Exception {
        when(agendaService.detalle(FAMILIA, 10L)).thenReturn(new CitaDetalle(10L, "Cumpleaños de Hugo",
                TipoAgenda.CUMPLEANOS, VIERNES, LocalTime.of(12, 0), null, null, false, List.of(), null,
                List.of(LUCIA, MARIO)));
        when(pendientesService.deCita(FAMILIA, 10L)).thenReturn(List.of());
        when(agendaService.detalle(FAMILIA, 8L)).thenReturn(FUNCION);

        assertThat(html("/agenda/10/detalle")).containsSubsequence("class=\"ficha varios\"",
                "var(--hijo-coral-f) 0px 22px, var(--hijo-azul-f) 22px 44px", "Cumpleaños de Hugo");
        assertThat(html("/agenda/8/detalle")).doesNotContain("varios").doesNotContain("--rayas");
    }

    /** «Cosa que preparar ligada»: su detalle a la izquierda y la cita a la derecha, con lo demás de esa cita. */
    @Test
    void cosaQuePrepararLigada() throws Exception {
        when(pendientesService.detalle(FAMILIA, 3L)).thenReturn(new PendienteDetalle(DISFRAZ, "Lo pide la tutora."));
        when(agendaService.detalle(FAMILIA, 8L)).thenReturn(FUNCION);
        when(pendientesService.deCita(FAMILIA, 8L)).thenReturn(List.of(DISFRAZ, MERIENDA));

        String html = html("/pendientes/3/detalle");

        assertThat(html).doesNotContain("det__cuerpo--sola");
        assertThat(html).containsSubsequence("Algo que preparar", "id=\"detalle-titulo\">Disfraz de pastor<",
                "Antes del viernes 18 de diciembre", "Vence en 4 días", "Material que comprar", "Tela marrón",
                "Cuerda", "Lo pide la tutora.", "Marcar hecho", "Es para",
                "data-detalle=\"/agenda/8/detalle\">Función de Navidad<", "Viernes 18 de diciembre, 17:30–19:00",
                "Para esta cita también hay que preparar", "Merienda para compartir",
                "href=\"/pendientes/3/editar\" data-detalle=\"/pendientes/3/editar?ventana=true\">Editar<");
        assertThat(html).contains("action=\"/pendientes/3/material/1\"").contains("value=\"/pendientes/3/detalle\"");
        // El propio disfraz no se repite entre lo demás de la cita.
        assertThat(html.indexOf("data-detalle=\"/pendientes/3/detalle\"")).isEqualTo(-1);
    }

    /** «Sin nada ligado»: una cosa que se repite enseña solo su detalle, con el día pulsado. */
    @Test
    void sinNadaLigado() throws Exception {
        when(agendaService.detalle(FAMILIA, 9L)).thenReturn(new CitaDetalle(9L, "Natación", TipoAgenda.EXTRAESCOLAR,
                LocalDate.of(2026, 9, 15), LocalTime.of(17, 30), LocalTime.of(18, 30), null, false,
                List.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), null, List.of(MARIO)));

        String html = html("/agenda/9/detalle?dia=2026-12-15");

        assertThat(html).contains("det__cuerpo--sola").doesNotContain("Lo que hay que preparar")
                .doesNotContain("Añadir algo que preparar");
        assertThat(html).containsSubsequence("Natación", "Martes 15 de diciembre", "mañana", "Cada martes y jueves");
        verify(pendientesService, never()).deCita(FAMILIA, 9L);
    }

    /** «Sin nada ligado»: una cosa que preparar suelta enseña solo su detalle. */
    @Test
    void cosaQuePrepararSuelta() throws Exception {
        when(pendientesService.detalle(FAMILIA, 5L)).thenReturn(new PendienteDetalle(new PendienteVista(5L,
                "Inscripción en natación", TipoPendiente.TRAMITE, LocalDate.of(2027, 1, 8), false, false, false,
                List.of(), List.of(), null), null));

        String html = html("/pendientes/5/detalle");

        assertThat(html).contains("det__cuerpo--sola").doesNotContain("Es para").contains("Familia");
    }

    /** «Editar y cancelar»: Editar lleva al editor de siempre y Cancelar solo cierra la ventana. */
    @Test
    void editarYCancelar() throws Exception {
        when(agendaService.detalle(FAMILIA, 8L)).thenReturn(FUNCION);
        when(pendientesService.deCita(FAMILIA, 8L)).thenReturn(List.of());

        String html = html("/agenda/8/detalle");

        assertThat(html).containsSubsequence("<button class=\"btn btn--compacto\" type=\"button\" data-cerrar>Cancelar</button>",
                "href=\"/agenda/8/editar\" data-detalle=\"/agenda/8/editar?ventana=true\">Editar</a>");
        assertThat(html).contains("Todavía no hay nada que preparar para ella.");
    }

    /** «Lo de otra familia»: no se ve y responde «no encontrado». */
    @Test
    void loDeOtraFamilia() throws Exception {
        when(agendaService.detalle(FAMILIA, 99L)).thenThrow(new NoEncontradoException());
        when(pendientesService.detalle(FAMILIA, 98L)).thenThrow(new NoEncontradoException());

        mvc.perform(get("/agenda/99/detalle").with(sesion())).andExpect(status().isNotFound());
        mvc.perform(get("/pendientes/98/detalle").with(sesion())).andExpect(status().isNotFound());
    }

    @Test
    void sinSesionLlevaAEntrar() throws Exception {
        mvc.perform(get("/agenda/8/detalle")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
