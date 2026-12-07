package es.thirdparent.pendientes;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.agenda.dto.CosaLigable;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.correo.dto.OrigenCorreo;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.controller.PendientesController;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.dto.PendienteVista.MaterialVista;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.FechaLimitePosteriorException;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec pendientes, «Trabajo con fecha límite», «Material del trabajo», «Disfraz para la actuación», «Fecha límite
 * posterior» y «En la agenda»: formulario, vuelta a la agenda y marcado por POST. Spec correo-del-cole, «Apuntar lo que faltaba», y spec acceso,
 * «Apuntar desde un correo de otra familia»: el formulario abierto desde la revisión de un correo.
 */
@WebMvcTest(PendientesController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class})
class PendientesControllerTest {

    private static final HijoVista MARIO = new HijoVista(6L, "Mario", "azul");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AsistenteService asistenteService;

    @MockitoBean
    private PendientesService pendientesService;

    @MockitoBean
    private AgendaService agendaService;

    @MockitoBean
    private HijosService hijosService;

    @MockitoBean
    private CorreoService correoService;

    /** Spec pendientes, «Trabajo con fecha límite». */
    @Test
    void trabajoDeCienciasConFechaLimite() throws Exception {
        mvc.perform(post("/pendientes").with(sesion()).with(csrf())
                        .param("titulo", "Trabajo de ciencias").param("tipo", "TRABAJO")
                        .param("fechaLimite", "2026-12-14").param("hijos", "6")
                        .param("material", "Cartulina\nPegamento\n\nRotuladores"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/familia"));
        verify(pendientesService).crear(eq(FAMILIA), argThat(f -> f.getFechaLimite().equals(LocalDate.of(2026, 12, 14))
                && f.getHijos().equals(List.of(6L))
                && f.elementosDeMaterial().equals(List.of("Cartulina", "Pegamento", "Rotuladores"))));
    }

    /** Spec pendientes, «Material del trabajo». */
    @Test
    void materialCompradoUnoAUno() throws Exception {
        mvc.perform(post("/pendientes/3/material/2").with(sesion()).with(csrf()).param("volver", "/familia"))
                .andExpect(redirectedUrl("/familia"));
        verify(pendientesService).alternarMaterial(FAMILIA, 3L, 2);
    }

    /** Spec pendientes, «Disfraz para la actuación». */
    @Test
    void disfrazLigadoALaActuacion() throws Exception {
        PendienteForm propuesto = new PendienteForm();
        propuesto.setAgendaId(7L);
        propuesto.setFechaLimite(LocalDate.of(2026, 12, 18));
        when(pendientesService.nuevo(FAMILIA, 7L)).thenReturn(propuesto);
        when(agendaService.ligables(FAMILIA)).thenReturn(List.of(new CosaLigable(7L, "Actuación de Navidad", LocalDate.of(2026, 12, 18))));

        mvc.perform(get("/pendientes/nuevo").param("agenda", "7").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2026-12-18\"")))
                .andExpect(content().string(containsString("<option value=\"7\" selected=\"selected\">")));
    }

    /** Spec pendientes, «Fecha límite posterior». */
    @Test
    void fechaLimitePosteriorVuelveAlFormulario() throws Exception {
        doThrow(new FechaLimitePosteriorException(LocalDate.of(2026, 12, 18))).when(pendientesService).crear(any(), any());

        mvc.perform(post("/pendientes").with(sesion()).with(csrf())
                        .param("titulo", "Comprar disfraz de pastor").param("tipo", "DISFRAZ")
                        .param("fechaLimite", "2026-12-19").param("agendaId", "7"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("pendiente", "fechaLimite"))
                .andExpect(content().string(containsString("18 de diciembre")));
    }

    @Test
    void volverNoLlevaAOtroSitio() throws Exception {
        mvc.perform(post("/pendientes/3/hecho").with(sesion()).with(csrf()).param("volver", "//malo.example"))
                .andExpect(redirectedUrl("/familia"));
    }

    /** Spec correo-del-cole, «Apuntar lo que faltaba». */
    @Test
    void apuntarLoQueFaltabaDesdeLaRevision() throws Exception {
        PendienteForm disfraz = new PendienteForm();
        disfraz.setTitulo("Disfraz de pastor");
        disfraz.setTipo(TipoPendiente.DISFRAZ);
        disfraz.setHijos(List.of(6L));
        when(correoService.formularioPendiente(FAMILIA, 5L, 0)).thenReturn(disfraz);
        when(correoService.origen(FAMILIA, 5L)).thenReturn(Optional.of(new OrigenCorreo("Función de Navidad", null)));
        when(hijosService.vistas(FAMILIA)).thenReturn(List.of(MARIO));

        mvc.perform(get("/pendientes/nuevo").param("correo", "5").param("sugerencia", "0").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Disfraz de pastor\"")))
                .andExpect(content().string(containsString("Desde el correo")))
                .andExpect(content().string(containsString("name=\"correo\" value=\"5\"")))
                .andExpect(content().string(containsString("name=\"sugerencia\" value=\"0\"")))
                .andExpect(content().string(containsString("href=\"/conectores\">Cancelar")));

        mvc.perform(post("/pendientes").with(sesion()).with(csrf())
                        .param("titulo", "Disfraz de pastor").param("tipo", "DISFRAZ").param("fechaLimite", "2026-12-18")
                        .param("hijos", "6").param("correo", "5").param("sugerencia", "0"))
                .andExpect(redirectedUrl("/conectores"));
        verify(pendientesService).crear(eq(FAMILIA), argThat(f -> f.getTitulo().equals("Disfraz de pastor")
                && f.getHijos().equals(List.of(6L))), eq(5L));
        verify(correoService).apuntadoDesdeRevision(FAMILIA, 5L, 0, "Disfraz de pastor (antes del 18 de diciembre)");
    }

    /** Spec acceso, «Apuntar desde un correo de otra familia». */
    @Test
    void apuntarDesdeUnCorreoDeOtraFamiliaNoExiste() throws Exception {
        when(correoService.origen(FAMILIA, 77L)).thenReturn(Optional.empty());
        when(correoService.formularioPendiente(FAMILIA, 77L, null)).thenThrow(new NoEncontradoException());

        mvc.perform(get("/pendientes/nuevo").param("correo", "77").with(sesion())).andExpect(status().isNotFound());
        mvc.perform(post("/pendientes").with(sesion()).with(csrf()).param("titulo", "Algo").param("tipo", "OTRO")
                        .param("fechaLimite", "2026-12-18").param("correo", "77"))
                .andExpect(status().isNotFound());
        verify(pendientesService, never()).crear(any(), any(), any());
        verify(pendientesService, never()).crear(any(), any());
    }

    /** Spec pendientes, «En la agenda»: `/pendientes` lleva a lo que hay que preparar, arriba del inicio. */
    @Test
    void losPendientesSeVenEnLaAgenda() throws Exception {
        mvc.perform(get("/pendientes").with(sesion())).andExpect(redirectedUrl("/familia#preparar"));
        mvc.perform(get("/pendientes").param("hijo", "6").with(sesion()))
                .andExpect(redirectedUrl("/familia?hijo=6#preparar"));
    }

    /** Spec pendientes, «En la agenda»: tras guardar un pendiente, lejano o vencido, se vuelve al inicio, donde sale arriba. */
    @Test
    void trasEditarVuelveALosDiasDelPendiente() throws Exception {
        mvc.perform(post("/pendientes/3").with(sesion()).with(csrf())
                        .param("titulo", "Inscripción en natación").param("tipo", "TRAMITE")
                        .param("fechaLimite", "2027-01-08"))
                .andExpect(redirectedUrl("/familia"));
        mvc.perform(post("/pendientes/3").with(sesion()).with(csrf())
                        .param("titulo", "Devolver la autorización").param("tipo", "TRAMITE")
                        .param("fechaLimite", "2026-12-11"))
                .andExpect(redirectedUrl("/familia"));
    }

    /** Spec agenda, «Añadir desde la cita»: al añadir o editar desde una cita se vuelve a ella; otra ruta se ignora. */
    @Test
    void desdeLaCitaSeVuelveALaCita() throws Exception {
        PendienteForm propuesto = new PendienteForm();
        propuesto.setAgendaId(8L);
        when(pendientesService.nuevo(FAMILIA, 8L)).thenReturn(propuesto);
        mvc.perform(get("/pendientes/nuevo").param("agenda", "8").param("volver", "/agenda/8/editar").with(sesion()))
                .andExpect(content().string(containsString("name=\"volver\" value=\"/agenda/8/editar\"")))
                .andExpect(content().string(containsString("href=\"/agenda/8/editar\">Cancelar")));

        mvc.perform(post("/pendientes").with(sesion()).with(csrf())
                        .param("titulo", "Llevar almuerzo").param("tipo", "OTRO").param("fechaLimite", "2026-12-18")
                        .param("agendaId", "8").param("volver", "/agenda/8/editar"))
                .andExpect(redirectedUrl("/agenda/8/editar"));
        mvc.perform(post("/pendientes/3").with(sesion()).with(csrf())
                        .param("titulo", "Llevar almuerzo").param("tipo", "OTRO").param("fechaLimite", "2026-12-18")
                        .param("volver", "/agenda/8/editar"))
                .andExpect(redirectedUrl("/agenda/8/editar"));
        mvc.perform(post("/pendientes/3").with(sesion()).with(csrf())
                        .param("titulo", "Llevar almuerzo").param("tipo", "OTRO").param("fechaLimite", "2026-12-18")
                        .param("volver", "https://otro.sitio/"))
                .andExpect(redirectedUrl("/familia"));
    }

    /** Spec agenda, «Aviso al apuntar algo que preparar». */
    @Test
    void avisoAlApuntarAlgoQuePreparar() throws Exception {
        mvc.perform(post("/pendientes").with(sesion()).with(csrf())
                        .param("titulo", "Comprar disfraz de pastor").param("tipo", "DISFRAZ")
                        .param("fechaLimite", "2026-12-17"))
                .andExpect(flash().attribute("hecho",
                        "Apuntado en lo que hay que preparar: Comprar disfraz de pastor (antes del 17 de diciembre)."));
    }

    /** Spec panel-familia, «Importante desde el formulario», en un pendiente. */
    @Test
    void pendienteImportanteDesdeElFormulario() throws Exception {
        mvc.perform(post("/pendientes").with(sesion()).with(csrf())
                        .param("titulo", "Pagar la excursión").param("tipo", "PAGO")
                        .param("fechaLimite", "2026-12-17").param("importante", "true"))
                .andExpect(status().is3xxRedirection());
        verify(pendientesService).crear(eq(FAMILIA), argThat(PendienteForm::isImportante));
    }
}
