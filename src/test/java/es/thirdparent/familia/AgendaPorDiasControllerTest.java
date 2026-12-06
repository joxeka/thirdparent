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
 * Spec agenda, «Lo que pasa y lo que hay que preparar», «Sin preparar a tiempo», «Diez días cada vez», «Más allá de la semana
 * que viene», «Filtro por hijo», «Cosa de la familia» y «Cita con hora» (cómo se ve). Spec pendientes, «Material del trabajo» y «Disfraz para
 * la actuación» (cómo se ven en la agenda) y «Direcciones de antes»: plantilla de la agenda por días, en el inicio, con su
 * servicio de verdad.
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

    /** Spec agenda, «Lo que pasa y lo que hay que preparar» y «Sin preparar a tiempo». */
    @Test
    void cadaDiaConSusDosCarriles() throws Exception {
        when(agendaService.ocurrencias(FAMILIA, HOY, HOY.plusDays(9))).thenReturn(List.of(
                cosa(1L, "Pediatra", TipoAgenda.MEDICO, HOY, LocalTime.of(17, 0), List.of(LUCIA)),
                cosa(7L, "Actuación de Navidad", TipoAgenda.COLE, HOY.plusDays(4), null, List.of(LUCIA))));
        when(pendientesService.sinHacer(FAMILIA)).thenReturn(List.of(
                pendiente(3L, "Devolver la autorización", TipoPendiente.TRAMITE, HOY.minusDays(3), List.of(LUCIA),
                        List.of(), null, null),
                pendiente(4L, "Comprar disfraz de pastor", TipoPendiente.DISFRAZ, HOY.plusDays(3), List.of(LUCIA),
                        List.of(new MaterialVista(0, "Corona", true), new MaterialVista(1, "Túnica", false)),
                        "Actuación de Navidad", 7L, HOY.plusDays(4))));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<span>Lo que pasa</span><span>Lo que hay que preparar</span>")))
                .andExpect(content().string(containsString("id=\"t-vencidos\"><span>Sin preparar a tiempo</span>")))
                .andExpect(content().string(containsString("falta falta--vencido\">hace 3 días")))
                .andExpect(content().string(containsString("class=\"evento\" data-color=\"coral\"")))
                .andExpect(content().string(containsString("17:00")))
                .andExpect(content().string(containsString("data-color=\"coral\">Luc")))
                .andExpect(content().string(containsString("class=\"tarea\" data-color=\"coral\"")))
                .andExpect(content().string(containsString("Para preparar</p>")))
                .andExpect(content().string(containsString("antes del jueves 17")))
                .andExpect(content().string(containsString("Para:</span>")))
                .andExpect(content().string(containsString("href=\"/agenda/7/editar\">Actuación de Navidad</a>")))
                .andExpect(content().string(containsString("viernes 18 de diciembre")))
                .andExpect(content().string(containsString("1 de 2 comprados")))
                .andExpect(content().string(containsString("action=\"/pendientes/4/material/1\"")))
                .andExpect(content().string(containsString("aria-label=\"Marcar hecho: Comprar disfraz de pastor\"")));
    }

    /** Spec agenda, «Lo urgente, primero» y «Aviso de plazo en la nota». */
    @Test
    void loQueCorrePrisaSaleArribaPorFechaLimite() throws Exception {
        when(pendientesService.sinHacer(FAMILIA)).thenReturn(List.of(
                pendiente(1L, "Devolver el libro de la biblioteca", TipoPendiente.OTRO, HOY.minusDays(2),
                        List.of(LUCIA), List.of(), null, null),
                pendiente(2L, "Pagar la excursión", TipoPendiente.PAGO, HOY.plusDays(1), List.of(LUCIA), List.of(),
                        "Excursión al Museo de Ciencias", 8L, HOY.plusDays(4)),
                pendiente(3L, "Firmar la autorización", TipoPendiente.TRAMITE, HOY.plusDays(2), List.of(LUCIA),
                        List.of(), "Excursión al Museo de Ciencias", 8L, HOY.plusDays(4)),
                pendiente(4L, "Inscripción en el campamento", TipoPendiente.TRAMITE, HOY.plusDays(4), List.of(),
                        List.of(), null, null)));

        String html = mvc.perform(get("/familia").with(sesion()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String prisa = html.substring(html.indexOf("data-bloque=\"prisa\""), html.indexOf("id=\"importantes-titulo\""));
        assertThat(prisa).containsSubsequence("Devolver el libro", "Vencido hace 2 días", "Pagar la excursión",
                "Vence mañana", "href=\"/agenda/8/editar\">Excursión al Museo de Ciencias</a>",
                "viernes 18 de diciembre", "Firmar la autorización", "Vence en 2 días");
        assertThat(prisa).doesNotContain("Inscripción en el campamento");
        assertThat(html.indexOf("data-bloque=\"prisa\"")).isLessThan(html.indexOf("id=\"importantes-titulo\""));
    }

    /** Spec agenda, «Nada corre prisa». */
    @Test
    void sinNadaQueCorraPrisaNoSaleElBloque() throws Exception {
        when(pendientesService.sinHacer(FAMILIA)).thenReturn(List.of(pendiente(4L, "Inscripción en el campamento",
                TipoPendiente.TRAMITE, HOY.plusDays(3), List.of(), List.of(), null, null)));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("Inscripción en el campamento")))
                .andExpect(content().string(not(containsString("data-bloque=\"prisa\""))));
    }

    /** Spec agenda, «Diez días cada vez» y «Más allá de la semana que viene». */
    @Test
    void diezDiasYPasoALosSiguientes() throws Exception {
        when(pendientesService.sinHacer(FAMILIA)).thenReturn(List.of(pendiente(3L, "Inscripción en natación",
                TipoPendiente.TRAMITE, LocalDate.of(2027, 1, 8), List.of(), List.of(), null, null)));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("href=\"/familia?desde=2026-12-24\">Siguientes 10 días")))
                .andExpect(content().string(containsString("Y 1 cosa que preparar más adelante.")))
                .andExpect(content().string(containsString("No hay nada apuntado en los próximos 10 días.")));
        verify(agendaService).ocurrencias(FAMILIA, HOY, LocalDate.of(2026, 12, 23));

        mvc.perform(get("/familia").param("desde", "2027-01-03").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Del 3 de enero al 12 de enero.")))
                .andExpect(content().string(containsString("Semana del 4 al 10 de enero")))
                .andExpect(content().string(containsString("Inscripción en natación")))
                .andExpect(content().string(containsString("href=\"/familia\">Desde hoy")));
        verify(agendaService).ocurrencias(FAMILIA, LocalDate.of(2027, 1, 3), LocalDate.of(2027, 1, 12));
    }

    /** Spec agenda, «Cosa de la familia». */
    @Test
    void sinHijosEsDeLaFamilia() throws Exception {
        when(agendaService.ocurrencias(FAMILIA, HOY, HOY.plusDays(9))).thenReturn(List.of(
                cosa(2L, "Último día de cole", TipoAgenda.COLE, HOY.plusDays(4), null, List.of())));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("data-hijo=\"familia\">Familia</span>")))
                .andExpect(content().string(containsString("Todo el d")));
    }

    /** Spec agenda, «Filtro por hijo»: solo lo de Mario y lo de toda la familia; un hijo ajeno se ignora. */
    @Test
    void filtroPorHijoYPorCarril() throws Exception {
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(LUCIA, MARIO));
        when(pendientesService.sinHacer(FAMILIA)).thenReturn(List.of(
                pendiente(3L, "Trabajo de los planetas", TipoPendiente.TRABAJO, HOY.plusDays(2), List.of(MARIO),
                        List.of(), null, null),
                pendiente(4L, "Cartulina para Lucía", TipoPendiente.MATERIAL, HOY.plusDays(2), List.of(LUCIA),
                        List.of(), null, null)));

        mvc.perform(get("/familia").param("hijo", "6").param("que", "preparar").with(sesion()))
                .andExpect(content().string(containsString("href=\"/familia?hijo=6&amp;que=preparar\" data-color=\"azul\" aria-current=\"true\"")))
                .andExpect(content().string(containsString("Trabajo de los planetas")))
                .andExpect(content().string(not(containsString("Cartulina para Luc"))))
                .andExpect(content().string(not(containsString("<span>Lo que pasa</span>"))));
        verify(agendaService, never()).ocurrencias(any(), any(), any());

        mvc.perform(get("/familia").param("hijo", "99").with(sesion()))
                .andExpect(content().string(containsString("Cartulina para Luc")));
    }

    /** Spec agenda, «Direcciones de antes». */
    @Test
    void laAgendaDeAntesLlevaAlInicio() throws Exception {
        mvc.perform(get("/agenda").param("hijo", "6").param("que", "preparar").with(sesion()))
                .andExpect(redirectedUrl("/familia?hijo=6&que=preparar"));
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
