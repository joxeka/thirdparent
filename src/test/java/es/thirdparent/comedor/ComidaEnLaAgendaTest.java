package es.thirdparent.comedor;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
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
 * Spec comedor, «Comen lo mismo» y «Filtrado por hijo»: la línea «Comida del cole» en la agenda por días del inicio, con su
 * servicio de verdad y el comedor sustituido por un doble.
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

    /** Spec comedor, «Comen lo mismo»: una sola línea, sin nombres, y el día sale aunque no tenga nada más. */
    @Test
    void comenLoMismoEnUnaLinea() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate manana = hoy.plusDays(1);
        when(comedorService.comidas(eq(FAMILIA), eq(hoy), eq(hoy.plusDays(9)), eq(null))).thenReturn(Map.of(manana,
                new ComidaDelDia(manana, List.of(new ComidaDelDia.Linea("General", List.of(BLANCA, ANTONIO),
                        "Macarrones", "Merluza", "Fruta")))));

        mvc.perform(get("/familia").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Comida del cole")))
                .andExpect(content().string(containsString("Macarrones · Merluza · Fruta")))
                .andExpect(content().string(not(containsString("data-color=\"coral\">Blanca"))))
                .andExpect(content().string(not(containsString("No hay nada apuntado"))))
                // La comida no cuenta en el resumen.
                .andExpect(content().string(not(containsString("<strong>0</strong>"))));
    }

    /** Spec comedor, «Filtrado por hijo»: la comida es la del hijo filtrado. */
    @Test
    void filtradoPorHijo() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(BLANCA, ANTONIO));
        when(comedorService.comidas(eq(FAMILIA), eq(hoy), eq(hoy.plusDays(9)), eq(BLANCA.id()))).thenReturn(Map.of(hoy,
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

    @Test
    void viendoSoloLoQuePrepararNoSale() throws Exception {
        mvc.perform(get("/familia").param("que", "preparar").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Comida del cole"))));
        verify(comedorService, never()).comidas(any(), any(), any(), any());
    }
}
