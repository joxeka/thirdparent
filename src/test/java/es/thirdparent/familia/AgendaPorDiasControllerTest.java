package es.thirdparent.familia;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.familia.controller.AgendaPorDiasController;
import es.thirdparent.familia.service.AgendaPorDiasService;
import es.thirdparent.familia.service.PanelFamiliaService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.dto.PendienteVista.MaterialVista;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec agenda, «Lo que vence antes, primero», «Nada que preparar», «Calendario de la semana», «Otra semana», «Filtro por
 * hijo», «Direcciones de antes» y «Cita con hora» (cómo se ve); «Detalle en una ventana» (los enlaces del inicio abren la ventana). Spec pendientes, «Material del trabajo» (desde el inicio):
 * plantilla del inicio con su servicio de verdad.
 */
@WebMvcTest(AgendaPorDiasController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class, AgendaPorDiasService.class})
class AgendaPorDiasControllerTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final HijoVista LUCIA = new HijoVista(5L, "Lucía", "coral");
    private static final HijoVista MARIO = new HijoVista(6L, "Mario", "azul");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AsistenteService asistenteService;

    @MockitoBean
    private AgendaService agendaService;

    @MockitoBean
    private PendientesService pendientesService;

    @MockitoBean
    private HijosService hijosService;

    @MockitoBean
    private ComedorService comedorService;

    @MockitoBean
    private PanelFamiliaService panelFamiliaService;

    @MockitoBean
    private CorreoService correoService;

    private static Ocurrencia cosa(long id, String titulo, TipoAgenda tipo, LocalDate fecha, LocalTime hora,
            List<HijoVista> hijos) {
        return new Ocurrencia(id, titulo, tipo, fecha, hora, null, false, false, hijos);
    }

    private static PendienteVista pendiente(long id, String titulo, TipoPendiente tipo, LocalDate fecha,
            List<HijoVista> hijos, List<MaterialVista> material, String para, Long agendaId) {
        return pendiente(id, titulo, tipo, fecha, hijos, material, para, agendaId, null);
    }

    private static PendienteVista pendiente(long id, String titulo, TipoPendiente tipo, LocalDate fecha,
            List<HijoVista> hijos, List<MaterialVista> material, String para, Long agendaId, LocalDate paraEl) {
        return new PendienteVista(id, titulo, tipo, fecha, false, false, fecha.isBefore(HOY), hijos, material, para,
                agendaId, paraEl);
    }

    /** Spec agenda, «Lo que vence antes, primero»; spec pendientes, «Material del trabajo» (desde el inicio). */
    @Test
    void loQueHayQuePrepararArribaPorFechaLimite() throws Exception {
        when(pendientesService.sinHacer(FAMILIA)).thenReturn(List.of(
                pendiente(1L, "Devolver el libro de la biblioteca", TipoPendiente.OTRO, HOY.minusDays(2),
                        List.of(LUCIA), List.of(), null, null),
                pendiente(2L, "Pagar la excursión", TipoPendiente.PAGO, HOY, List.of(LUCIA),
                        List.of(new MaterialVista(0, "Sobre", true), new MaterialVista(1, "8 euros", false)),
                        "Excursión al Museo de Ciencias", 8L, HOY.plusDays(4)),
                pendiente(3L, "Inscripción en natación", TipoPendiente.TRAMITE, LocalDate.of(2027, 1, 8),
                        List.of(), List.of(), null, null)));

        String html = mvc.perform(get("/familia").with(sesion()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String preparar = html.substring(html.indexOf("data-bloque=\"preparar\""), html.indexOf("id=\"agenda\""));
        assertThat(preparar).containsSubsequence("Devolver el libro", "<strong>2</strong><span>días tarde</span>",
                "<strong>Hoy</strong>", "Pagar la excursión",
                "href=\"/agenda/8/editar\" data-detalle=\"/agenda/8/detalle\">Excursión al Museo de Ciencias</a>", "viernes 18 de diciembre",
                "<strong>25</strong><span>días</span>", "Inscripción en natación");
        assertThat(preparar).contains("aria-label=\"Marcar hecho: Pagar la excursión\"")
                .contains("1 de 2 comprados").contains("action=\"/pendientes/2/material/1\"")
                .contains("data-hijo=\"familia\">Familia</span>");
        assertThat(html.indexOf("data-bloque=\"preparar\"")).isLessThan(html.indexOf("id=\"agenda\""));
    }

    /** Spec agenda, «Nada que preparar». */
    @Test
    void sinNadaQuePreparar() throws Exception {
        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("No hay nada que preparar.")))
                // Spec agenda, «Apuntar desde el inicio»: los dos botones abren el formulario en la ventana.
                .andExpect(content().string(containsString("href=\"/agenda/nueva\" data-detalle=\"/agenda/nueva?ventana=true\">Apuntar una cita")))
                .andExpect(content().string(containsString("href=\"/pendientes/nuevo\" data-detalle=\"/pendientes/nuevo?ventana=true\">Apuntar algo que preparar")));
    }

    /** Spec agenda, «Calendario de la semana» y «Cita con hora» (cómo se ve). */
    @Test
    void agendaDeLaSemanaDeLunesADomingo() throws Exception {
        when(agendaService.ocurrencias(FAMILIA, HOY, HOY.plusDays(6))).thenReturn(List.of(
                cosa(1L, "Pediatra", TipoAgenda.MEDICO, HOY, LocalTime.of(17, 0), List.of(LUCIA)),
                cosa(7L, "Actuación de Navidad", TipoAgenda.COLE, HOY.plusDays(4), null, List.of(LUCIA))));
        when(pendientesService.sinHacer(FAMILIA)).thenReturn(List.of(pendiente(4L, "Comprar disfraz de pastor",
                TipoPendiente.DISFRAZ, HOY.plusDays(3), List.of(LUCIA), List.of(), "Actuación de Navidad", 7L,
                HOY.plusDays(4))));

        String html = mvc.perform(get("/familia").with(sesion()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String agenda = html.substring(html.indexOf("id=\"agenda\""));
        assertThat(agenda).contains("del 14 al 20 de diciembre").contains("aria-current=\"date\"")
                .containsSubsequence("17:00", "href=\"/agenda/1/editar\" data-detalle=\"/agenda/1/detalle?dia=2026-12-14\">Pediatra</a>", "Todo el día",
                        "href=\"/agenda/7/editar\" data-detalle=\"/agenda/7/detalle?dia=2026-12-18\">Actuación de Navidad</a>", "1 cosa que preparar",
                        "Comprar disfraz de pastor")
                .contains("data-color=\"coral\">Lucía</span>")
                .doesNotContain("Esta semana</a>");
    }

    /** Spec panel-familia, «Cita de varios hijos»: en el calendario, borde en rayas con los colores de los dos. */
    @Test
    void citaDeVariosHijosEnRayas() throws Exception {
        when(agendaService.ocurrencias(FAMILIA, HOY, HOY.plusDays(6))).thenReturn(List.of(
                cosa(1L, "Cumpleaños de Hugo", TipoAgenda.CUMPLEANOS, HOY, LocalTime.of(12, 0), List.of(LUCIA, MARIO)),
                cosa(2L, "Natación", TipoAgenda.EXTRAESCOLAR, HOY, LocalTime.of(17, 30), List.of(MARIO))));

        String html = mvc.perform(get("/familia").with(sesion()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String agenda = html.substring(html.indexOf("id=\"agenda\""));
        assertThat(agenda).containsSubsequence("class=\"cita-cal varios\"",
                "--rayas: repeating-linear-gradient(-45deg, var(--hijo-coral-f) 0px 22px, var(--hijo-azul-f) 22px 44px)",
                "Cumpleaños de Hugo", "data-color=\"coral\">Lucía</span>", "data-color=\"azul\">Mario</span>",
                "<article class=\"cita-cal\" data-color=\"azul\">", "Natación");
    }

    /** Spec agenda, «Otra semana»: los enlaces vuelven al calendario, no al principio de la página. */
    @Test
    void pasoALaSemanaSiguiente() throws Exception {
        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("href=\"/familia?desde=2026-12-21#agenda\">Siguiente")))
                .andExpect(content().string(containsString("href=\"/familia?desde=2026-12-07#agenda\">‹ Anterior")));

        mvc.perform(get("/familia").param("desde", "2026-12-23").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("del 21 al 27 de diciembre")))
                .andExpect(content().string(containsString("href=\"/familia#agenda\">Esta semana")));
        verify(agendaService).ocurrencias(FAMILIA, LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 27));
    }

    /** Spec agenda, «Filtro por hijo»: solo lo de Mario y lo de toda la familia; un hijo ajeno se ignora. */
    @Test
    void filtroPorHijo() throws Exception {
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(LUCIA, MARIO));
        when(agendaService.ocurrencias(FAMILIA, HOY, HOY.plusDays(6))).thenReturn(List.of(
                cosa(1L, "Natación", TipoAgenda.EXTRAESCOLAR, HOY, LocalTime.of(17, 30), List.of(MARIO)),
                cosa(2L, "Pediatra de Lucía", TipoAgenda.MEDICO, HOY, LocalTime.of(10, 0), List.of(LUCIA))));
        when(pendientesService.sinHacer(FAMILIA)).thenReturn(List.of(
                pendiente(3L, "Trabajo de los planetas", TipoPendiente.TRABAJO, HOY.plusDays(2), List.of(MARIO),
                        List.of(), null, null),
                pendiente(4L, "Cartulina para Lucía", TipoPendiente.MATERIAL, HOY.plusDays(2), List.of(LUCIA),
                        List.of(), null, null)));

        mvc.perform(get("/familia").param("hijo", "6").with(sesion()))
                .andExpect(content().string(containsString("href=\"/familia?hijo=6\" data-color=\"azul\" aria-current=\"true\"")))
                .andExpect(content().string(containsString("Trabajo de los planetas")))
                .andExpect(content().string(containsString("Natación")))
                .andExpect(content().string(not(containsString("Cartulina para Luc"))))
                .andExpect(content().string(not(containsString("Pediatra de Luc"))));

        mvc.perform(get("/familia").param("hijo", "99").with(sesion()))
                .andExpect(content().string(containsString("Cartulina para Luc")));
    }

    /** Spec agenda, «Direcciones de antes». */
    @Test
    void laAgendaDeAntesLlevaAlInicio() throws Exception {
        mvc.perform(get("/agenda").param("desde", "2027-01-08").param("hijo", "6").param("que", "preparar")
                        .with(sesion()))
                .andExpect(redirectedUrl("/familia?desde=2027-01-08&hijo=6"));
        mvc.perform(get("/agenda").with(sesion())).andExpect(redirectedUrl("/familia"));
    }

    /** Spec asistente, «Sin clave de IA»: sin clave no hay botón; con ella, la ventana lleva el token CSRF. */
    @Test
    void botonDelAsistenteSoloConIa() throws Exception {
        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(not(containsString("id=\"asis-abrir\""))));
        when(asistenteService.disponible()).thenReturn(true);
        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("id=\"asis-abrir\"")))
                .andExpect(content().string(containsString("data-csrf=\"")))
                .andExpect(content().string(containsString("/js/asistente.js")));
    }

    /** Spec agenda, «Preparar algo tras apuntar»: el aviso ofrece lo que hay que preparar, ligado. */
    @Test
    void avisoTrasApuntarConPreparar() throws Exception {
        mvc.perform(get("/familia").with(sesion())
                        .flashAttr("hecho", "Apuntado en la agenda: Actuación de Navidad (18 de diciembre).")
                        .flashAttr("prepararPara", 40L))
                .andExpect(content().string(containsString("Apuntado en la agenda: Actuación de Navidad (18 de diciembre).")))
                .andExpect(content().string(containsString("href=\"/pendientes/nuevo?agenda=40\"")));
    }
}
