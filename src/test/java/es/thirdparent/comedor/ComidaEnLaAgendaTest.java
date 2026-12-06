package es.thirdparent.comedor;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.comedor.dto.ComidaDelDia;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.familia.controller.AgendaPorDiasController;
import es.thirdparent.familia.service.AgendaPorDiasService;
import es.thirdparent.familia.service.PanelFamiliaService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec comedor, «Comen lo mismo» y «Filtrado por hijo»: la «Comida del cole», plegada en cada día de la agenda de la semana
 * del inicio, con su servicio de verdad y el comedor sustituido por un doble.
 */
@WebMvcTest(AgendaPorDiasController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class, AgendaPorDiasService.class})
class ComidaEnLaAgendaTest {

    private static final HijoVista BLANCA = new HijoVista(1L, "Blanca", "coral");
    private static final HijoVista ANTONIO = new HijoVista(2L, "Antonio", "azul");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private Clock reloj;

    @MockitoBean
    private AsistenteService asistenteService;

    @MockitoBean
    private PanelFamiliaService panelFamiliaService;

    @MockitoBean
    private CorreoService correoService;

    @MockitoBean
    private AgendaService agendaService;

    @MockitoBean
    private PendientesService pendientesService;

    @MockitoBean
    private HijosService hijosService;

    @MockitoBean
    private ComedorService comedorService;

    /** Spec comedor, «Comen lo mismo»: una sola línea, sin nombres, plegada en su día aunque no tenga citas. */
    @Test
    void comenLoMismoEnUnaLinea() throws Exception {
        LocalDate lunes = lunes();
        LocalDate miercoles = lunes.plusDays(2);
        when(comedorService.comidas(eq(FAMILIA), eq(lunes), eq(lunes.plusDays(6)), eq(null))).thenReturn(Map.of(miercoles,
                new ComidaDelDia(miercoles, List.of(new ComidaDelDia.Linea("General", List.of(BLANCA, ANTONIO),
                        "Macarrones", "Merluza", "Fruta")))));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<summary>Comedor</summary>")))
                .andExpect(content().string(containsString("Comida del cole")))
                .andExpect(content().string(containsString("Macarrones · Merluza · Fruta")))
                .andExpect(content().string(not(containsString("data-color=\"coral\">Blanca"))))
                // La comida no es una cita.
                .andExpect(content().string(containsString("No hay citas esta semana.")));
    }

    /** Spec comedor, «Filtrado por hijo»: la comida es la del hijo filtrado. */
    @Test
    void filtradoPorHijo() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(BLANCA, ANTONIO));
        when(comedorService.comidas(eq(FAMILIA), eq(lunes()), eq(lunes().plusDays(6)), eq(BLANCA.id()))).thenReturn(Map.of(hoy,
                new ComidaDelDia(hoy, List.of(new ComidaDelDia.Linea("General", List.of(BLANCA), "Lentejas", null,
                        "Fruta")))));

        mvc.perform(get("/familia").param("hijo", "1").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lentejas · Fruta")));
    }

    @Test
    void conVariosMenusCadaLineaDiceDeQuien() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        when(comedorService.comidas(eq(FAMILIA), any(), any(), eq(null))).thenReturn(Map.of(hoy, new ComidaDelDia(hoy,
                List.of(new ComidaDelDia.Linea("General", List.of(BLANCA), "Lentejas", null, null),
                        new ComidaDelDia.Linea("Sólido", List.of(ANTONIO), "Puré", null, null)))));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(content().string(containsString("data-color=\"coral\">Blanca")))
                .andExpect(content().string(containsString("data-color=\"azul\">Antonio")));
    }

    private LocalDate lunes() {
        return LocalDate.now(reloj).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
