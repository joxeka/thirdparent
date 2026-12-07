package es.thirdparent.familia;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.agenda.controller.AgendaController;
import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.controller.PendientesController;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec agenda, «Apuntar y editar en la ventana»: «Editar y cancelar», «Apuntar desde el inicio», «Algo mal escrito» y
 * «Borrar con confirmación». La ventana pide el formulario con {@code ventana=true}; sin él, las páginas de siempre.
 */
@WebMvcTest({AgendaController.class, PendientesController.class})
@Import({SeguridadConfig.class, SesionDePrueba.class})
class EditarEnVentanaTest {

    private static final LocalDate VIERNES = LocalDate.of(2026, 12, 18);
    private static final HijoVista LUCIA = new HijoVista(5L, "Lucía", "coral");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AsistenteService asistenteService;

    @MockitoBean
    private AgendaService agendaService;

    @MockitoBean
    private HijosService hijosService;

    @MockitoBean
    private CorreoService correoService;

    @MockitoBean
    private PendientesService pendientesService;

    private static AgendaForm funcion() {
        AgendaForm f = new AgendaForm();
        f.setTitulo("Función de Navidad");
        f.setTipo(TipoAgenda.COLE);
        f.setFecha(VIERNES);
        f.setHoraInicio(LocalTime.of(17, 30));
        return f;
    }

    private String html(org.springframework.test.web.servlet.RequestBuilder peticion) throws Exception {
        return mvc.perform(peticion).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    /** «Editar y cancelar»: el formulario llega sin la página alrededor, con volver, borrar, cancelar y guardar. */
    @Test
    void elFormularioDeUnaCitaEnLaVentana() throws Exception {
        when(agendaService.formulario(FAMILIA, 8L)).thenReturn(funcion());
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(LUCIA));
        when(agendaService.correoDe(FAMILIA, 8L)).thenReturn(Optional.empty());

        String html = html(get("/agenda/8/editar").param("ventana", "true").with(sesion()));

        assertThat(html).doesNotContain("<html").doesNotContain("<h1").doesNotContain("data-bloque=\"preparar-cita\"");
        assertThat(html).containsSubsequence("data-detalle=\"/agenda/8/detalle\">‹ Volver al detalle</a>",
                "id=\"detalle-titulo\">Editar cita</h2>",
                "<form id=\"ventana-form\" class=\"hoja-form\" action=\"/agenda/8\" method=\"post\" novalidate>",
                "name=\"_csrf\"", "name=\"titulo\" value=\"Funci&oacute;n de Navidad\"", "data-color=\"coral\"",
                "name=\"ventana\" value=\"true\"", "</form>",
                "data-confirmar hidden", "¿Borrar «Función de Navidad»?", "action=\"/agenda/8/borrar\"",
                "data-pedir-borrar>Borrar</button>", "data-detalle=\"/agenda/8/detalle\">Cancelar</a>",
                "form=\"ventana-form\">Guardar</button>");
    }

    /** «Editar y cancelar»: al guardar, la ventana vuelve al detalle de la cita, sin aviso suelto para luego. */
    @Test
    void alGuardarVuelveAlDetalle() throws Exception {
        mvc.perform(post("/agenda/8").with(sesion()).with(csrf()).param("ventana", "true")
                        .param("titulo", "Función de Navidad").param("tipo", "COLE").param("fecha", "2026-12-18")
                        .param("horaInicio", "18:00"))
                .andExpect(redirectedUrl("/agenda/8/detalle"))
                .andExpect(flash().attributeCount(0));
        verify(agendaService).actualizar(eq(FAMILIA), eq(8L), any(AgendaForm.class));

        mvc.perform(post("/pendientes/3").with(sesion()).with(csrf()).param("ventana", "true")
                        .param("titulo", "Disfraz de pastor").param("tipo", "DISFRAZ")
                        .param("fechaLimite", "2026-12-17"))
                .andExpect(redirectedUrl("/pendientes/3/detalle"));
    }

    /** «Apuntar desde el inicio»: se apunta en la ventana y se ve el detalle de lo nuevo. */
    @Test
    void apuntarEnLaVentana() throws Exception {
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(LUCIA));
        when(pendientesService.nuevo(FAMILIA, 8L)).thenReturn(new PendienteForm());

        assertThat(html(get("/agenda/nueva").param("ventana", "true").with(sesion())))
                .contains("id=\"detalle-titulo\">Apuntar una cita</h2>").contains("action=\"/agenda\"")
                .contains("data-cerrar>Cancelar</button>").contains("form=\"ventana-form\">Apuntar</button>")
                .doesNotContain("Volver al detalle").doesNotContain("data-pedir-borrar");
        assertThat(html(get("/pendientes/nuevo").param("agenda", "8").param("ventana", "true").with(sesion())))
                .contains("id=\"detalle-titulo\">Apuntar algo que preparar</h2>").contains("action=\"/pendientes\"");

        when(agendaService.crear(eq(FAMILIA), any(AgendaForm.class))).thenReturn(12L);
        mvc.perform(post("/agenda").with(sesion()).with(csrf()).param("ventana", "true")
                        .param("titulo", "Cumpleaños de Hugo").param("tipo", "CUMPLEANOS").param("fecha", "2026-12-19"))
                .andExpect(redirectedUrl("/agenda/12/detalle"));

        when(pendientesService.crear(eq(FAMILIA), any(PendienteForm.class))).thenReturn(15L);
        mvc.perform(post("/pendientes").with(sesion()).with(csrf()).param("ventana", "true")
                        .param("titulo", "Regalo para Hugo").param("tipo", "OTRO").param("fechaLimite", "2026-12-18"))
                .andExpect(redirectedUrl("/pendientes/15/detalle"));
    }

    /** «Algo mal escrito»: los errores se pintan dentro de la ventana y no se guarda nada. */
    @Test
    void conErroresVuelveElFormularioMarcado() throws Exception {
        String html = html(post("/agenda/8").with(sesion()).with(csrf()).param("ventana", "true")
                .param("titulo", "Función de Navidad").param("tipo", "COLE"));

        assertThat(html).doesNotContain("<html").contains("id=\"ventana-form\"")
                .contains("id=\"fecha\"").contains("aria-invalid=\"true\"").contains("id=\"fecha-error\"");
        verify(agendaService, never()).actualizar(eq(FAMILIA), eq(8L), any(AgendaForm.class));
    }

    /** Lo del correo y lo del asistente siguen yendo por su página, aunque llegue «ventana». */
    @Test
    void sinVentanaLasPaginasDeSiempre() throws Exception {
        when(agendaService.formulario(FAMILIA, 8L)).thenReturn(funcion());
        when(agendaService.correoDe(FAMILIA, 8L)).thenReturn(Optional.empty());

        assertThat(html(get("/agenda/8/editar").with(sesion()))).contains("<html").contains("<h1>Editar en la agenda</h1>")
                .doesNotContain("ventana-form");
        when(asistenteService.quedaPreparacion(FAMILIA)).thenReturn(false);
        mvc.perform(post("/agenda").with(sesion()).with(csrf()).param("ventana", "true").param("asistente", "true")
                        .param("titulo", "Natación").param("tipo", "EXTRAESCOLAR").param("fecha", "2026-12-15"))
                .andExpect(redirectedUrl("/familia"));
    }
}
