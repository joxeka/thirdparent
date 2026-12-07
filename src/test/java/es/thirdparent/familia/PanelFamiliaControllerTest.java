package es.thirdparent.familia;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import es.thirdparent.correo.dto.AvisosCorreo;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.correo.service.ReglasRemitenteService;
import es.thirdparent.familia.controller.AgendaPorDiasController;
import es.thirdparent.familia.controller.FamiliaController;
import es.thirdparent.familia.dto.Importante;
import es.thirdparent.familia.service.AgendaPorDiasService;
import es.thirdparent.familia.service.PanelFamiliaService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec panel-familia, «Saludo del día», «Actividad repetida hoy», «Sin importantes», «Cosa de dos hijos», «Recién
 * registrada» y «Sin fichas de los hijos»; spec panel-familia (correo-del-cole), «Correos por revisar» y «Conexión
 * caída»: el inicio, que es la agenda, con su servicio de verdad. Hoy es el lunes 14 de diciembre de 2026.
 */
@WebMvcTest({AgendaPorDiasController.class, FamiliaController.class})
@Import({SeguridadConfig.class, SesionDePrueba.class, AgendaPorDiasService.class})
class PanelFamiliaControllerTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final HijoVista LUCIA = new HijoVista(1L, "Lucía", "coral");
    private static final HijoVista MARIO = new HijoVista(2L, "Mario", "azul");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AsistenteService asistenteService;

    @MockitoBean
    private AgendaService agendaService;

    @MockitoBean
    private PendientesService pendientesService;

    @MockitoBean
    private ComedorService comedorService;

    @MockitoBean
    private PanelFamiliaService panelFamiliaService;

    @MockitoBean
    private HijosService hijosService;

    @MockitoBean
    private CorreoService correoService;

    @MockitoBean
    private ReglasRemitenteService reglasRemitenteService;

    private void hijos(HijoVista... hijos) {
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(hijos));
    }

    /** Spec panel-familia, «Saludo del día»; «Sin importantes»; «Sin fichas de los hijos». */
    @Test
    void saludaConLaFechaDeHoyYEmpiezaPorLaAgenda() throws Exception {
        hijos(LUCIA);

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hola, <span>Jos")))
                .andExpect(content().string(containsString("Lunes, 14 de diciembre")))
                .andExpect(content().string(containsString("Lo que marques como importante saldrá aquí")))
                .andExpect(content().string(containsString("No hay nada que preparar.")))
                .andExpect(content().string(containsString("No hay citas esta semana.")))
                .andExpect(content().string(not(containsString("hijos-titulo"))))
                .andExpect(content().string(not(containsString("pendientes-titulo"))))
                .andExpect(content().string(not(containsString("href=\"/agenda\""))));
    }

    /** Spec panel-familia, «Actividad repetida hoy». */
    @Test
    void laActividadRepetidaDeHoySaleEnHoy() throws Exception {
        hijos(MARIO);
        when(agendaService.ocurrencias(FAMILIA, HOY, HOY.plusDays(6))).thenReturn(List.of(new Ocurrencia(10L,
                "Natación", TipoAgenda.EXTRAESCOLAR, HOY, LocalTime.of(17, 30), null, false, true, List.of(MARIO))));

        String html = mvc.perform(get("/familia").with(sesion())).andReturn().getResponse().getContentAsString();
        int hoy = html.indexOf("aria-current=\"date\"");
        org.assertj.core.api.Assertions.assertThat(hoy).isPositive();
        int manana = html.indexOf("<li class=\"dia-cal", hoy);
        String diaDeHoy = html.substring(hoy, manana > 0 ? manana : html.length());
        org.assertj.core.api.Assertions.assertThat(diaDeHoy).contains("Hoy").contains("17:30").contains("Natación");
    }

    /** Spec panel-familia, «Cosa de dos hijos»; Importantes con su botón para quitarlo y, si es para una cita, cuál. */
    @Test
    void loImportanteVaEncimaConLosNombresDeCadaHijo() throws Exception {
        hijos(MARIO, LUCIA);
        Ocurrencia cumple = new Ocurrencia(3L, "Cumpleaños de Hugo", TipoAgenda.CUMPLEANOS, HOY.plusDays(1),
                LocalTime.of(12, 0), null, true, false, List.of(MARIO, LUCIA));
        PendienteVista autorizacion = new PendienteVista(9L, "Firmar la autorización", TipoPendiente.TRAMITE,
                HOY.plusDays(2), false, true, false, List.of(LUCIA), List.of(), "Excursión al museo", 8L,
                HOY.plusDays(4));
        when(panelFamiliaService.importantes(FAMILIA, null)).thenReturn(List.of(
                new Importante(cumple.fecha(), cumple, null), new Importante(autorizacion.fechaLimite(), null,
                        autorizacion)));

        String html = mvc.perform(get("/familia").with(sesion())).andReturn().getResponse().getContentAsString();
        int bloque = html.indexOf("id=\"importantes-titulo\"");
        org.assertj.core.api.Assertions.assertThat(bloque).isPositive();
        String importantes = html.substring(bloque, html.indexOf("</section>", bloque));
        org.assertj.core.api.Assertions.assertThat(importantes)
                .contains("<span class=\"chip\" data-color=\"azul\">Mario</span>")
                .contains("<span class=\"chip\" data-color=\"coral\">Luc")
                .contains("Antes del <mark>miércoles 16</mark>")
                .contains("Para: Excursión al museo, viernes 18 de diciembre")
                .contains("action=\"/agenda/3/importante\"").contains("action=\"/pendientes/9/importante\"")
                .contains("name=\"_csrf\"").contains("Quitar de importantes");
    }

    /** Fuera de hoy, lo importante no se repite. */
    @Test
    void loImportanteSoloSaleEnLosDiasDesdeHoy() throws Exception {
        hijos(LUCIA);
        mvc.perform(get("/familia").param("desde", "2026-12-24").with(sesion()))
                .andExpect(content().string(not(containsString("importantes-titulo"))));
    }

    /** Spec panel-familia, «Recién registrada». */
    @Test
    void sinHijosInvitaAAnadirElPrimero() throws Exception {
        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("Añadir a mi primer hijo")))
                .andExpect(content().string(containsString("href=\"/hijos/nuevo\"")))
                .andExpect(content().string(not(containsString("aria-label=\"Ver lo de\""))));
    }

    /** Spec panel-familia, «Correos por revisar». */
    @Test
    void avisaDeLosCorreosPorRevisar() throws Exception {
        when(correoService.avisos(FAMILIA)).thenReturn(new AvisosCorreo(2, false));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("Tienes 2 correos del cole por revisar.")))
                .andExpect(content().string(containsString("href=\"/conectores\"")))
                .andExpect(content().string(not(containsString("ha dejado de leerse"))));
    }

    /** Spec panel-familia, «Conexión caída». */
    @Test
    void avisaDeQueElCorreoHaDejadoDeLeerse() throws Exception {
        when(correoService.avisos(FAMILIA)).thenReturn(new AvisosCorreo(0, true));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("El correo del cole ha dejado de leerse")))
                .andExpect(content().string(containsString("data-avisos=\"correo\"")))
                .andExpect(content().string(not(containsString("por revisar"))));
    }

    /** Spec panel-familia, «Avisos del correo»: sin nada pendiente, ningún aviso. */
    @Test
    void sinNadaDelCorreoNoHayAviso() throws Exception {
        when(correoService.avisos(FAMILIA)).thenReturn(AvisosCorreo.NINGUNO);

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(not(containsString("data-avisos=\"correo\""))));
    }

    /** Los ajustes solo tienen ya las reglas por remitente: no queda nada que guardar ahí. */
    @Test
    void losAjustesYaNoTienenLosDiasDePendientes() throws Exception {
        when(reglasRemitenteService.listar(any())).thenReturn(List.of());

        mvc.perform(get("/familia/ajustes").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("De quién son los correos de cada remitente")))
                .andExpect(content().string(not(containsString("diasPendientes"))));
        mvc.perform(post("/familia/ajustes").with(sesion()).with(csrf()).param("diasPendientes", "14"))
                .andExpect(status().isMethodNotAllowed());
    }
}
