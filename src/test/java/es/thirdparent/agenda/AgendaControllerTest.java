package es.thirdparent.agenda;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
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
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.agenda.controller.AgendaController;
import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.correo.dto.OrigenCorreo;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec agenda, «Cita con hora», «Hora de fin anterior» y «Apuntar más allá». Spec
 * correo-del-cole, «Apuntar otra cosa del correo». Spec agenda, «Autorización de la excursión» y «Cita sin nada que
 * preparar».
 */
@WebMvcTest(AgendaController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class})
class AgendaControllerTest {

    private static final LocalDate LUNES = LocalDate.of(2026, 12, 14);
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

    private static AgendaForm excursion() {
        AgendaForm f = new AgendaForm();
        f.setTitulo("Excursión al Museo de Ciencias");
        f.setTipo(TipoAgenda.COLE);
        f.setFecha(LUNES.plusDays(4));
        return f;
    }

    /** Spec agenda, «Autorización de la excursión». */
    @Test
    void elDetalleDeLaCitaEnsenaLoQueHayQuePreparar() throws Exception {
        when(agendaService.formulario(FAMILIA, 8L)).thenReturn(excursion());
        when(pendientesService.deCita(FAMILIA, 8L)).thenReturn(List.of(
                new PendienteVista(2L, "Pagar la excursión", TipoPendiente.PAGO, LUNES.plusDays(1), false, false,
                        false, List.of(LUCIA), List.of(), "Excursión al Museo de Ciencias", 8L, LUNES.plusDays(4)),
                new PendienteVista(3L, "Firmar la autorización", TipoPendiente.TRAMITE, LUNES.plusDays(2), false,
                        false, false, List.of(LUCIA), List.of(), "Excursión al Museo de Ciencias", 8L,
                        LUNES.plusDays(4))));

        mvc.perform(get("/agenda/8/editar").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-bloque=\"preparar-cita\"")))
                .andExpect(content().string(containsString("Pagar la excursión")))
                .andExpect(content().string(containsString("Vence mañana")))
                .andExpect(content().string(containsString("Firmar la autorización")))
                .andExpect(content().string(containsString("action=\"/pendientes/3/hecho\"")))
                .andExpect(content().string(containsString("href=\"/pendientes/3/editar?volver=/agenda/8/editar\"")))
                .andExpect(content().string(containsString("value=\"/agenda/8/editar\"")))
                .andExpect(content().string(containsString("href=\"/pendientes/nuevo?agenda=8&amp;volver=/agenda/8/editar\">Añadir algo que preparar")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("class=\"cita-de\""))));
    }

    /** Spec agenda, «Cita sin nada que preparar». */
    @Test
    void citaSinNadaQuePreparar() throws Exception {
        when(agendaService.formulario(FAMILIA, 8L)).thenReturn(excursion());

        mvc.perform(get("/agenda/8/editar").with(sesion()))
                .andExpect(content().string(containsString("Todavía no hay nada que preparar para esta cita.")))
                .andExpect(content().string(containsString("href=\"/pendientes/nuevo?agenda=8&amp;volver=/agenda/8/editar\">Añadir algo que preparar")));
    }

    /** Spec agenda, «Cita con hora». */
    @Test
    void citaConHoraParaLucia() throws Exception {
        mvc.perform(post("/agenda").with(sesion()).with(csrf())
                        .param("titulo", "Pediatra: revisión de los 6 años").param("tipo", "MEDICO")
                        .param("fecha", "2026-12-14").param("horaInicio", "17:00").param("hijos", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/familia"));
        verify(agendaService).crear(eq(FAMILIA), argThat(f -> f.getHoraInicio().equals(LocalTime.of(17, 0))
                && f.getHijos().equals(List.of(5L)) && f.getTipo() == TipoAgenda.MEDICO));
    }

    /** Spec agenda, «Apuntar más allá»: lo apuntado en otra semana vuelve al inicio en la semana donde cae. */
    @Test
    void apuntarMasAllaVuelveASusDias() throws Exception {
        mvc.perform(post("/agenda").with(sesion()).with(csrf())
                        .param("titulo", "Revisión del dentista").param("tipo", "MEDICO")
                        .param("fecha", "2027-01-20").param("horaInicio", "10:00"))
                .andExpect(redirectedUrl("/familia?desde=2027-01-20"));
    }

    /** Spec agenda, «Hora de fin anterior». */
    @Test
    void horaDeFinAnteriorVuelveAlFormulario() throws Exception {
        mvc.perform(post("/agenda").with(sesion()).with(csrf())
                        .param("titulo", "Tutoría").param("tipo", "COLE").param("fecha", "2026-12-17")
                        .param("horaInicio", "18:00").param("horaFin", "17:00"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("cosa", "horaFin"))
                .andExpect(content().string(containsString("La hora de fin tiene que ser posterior a la de inicio.")));
        verify(agendaService, never()).crear(any(), any());
    }

    /** Spec correo-del-cole, «Apuntar otra cosa del correo». */
    @Test
    void apuntarOtraCosaDelCorreo() throws Exception {
        AgendaForm desdeCorreo = new AgendaForm();
        desdeCorreo.setTitulo("Función de Navidad");
        desdeCorreo.setTipo(TipoAgenda.COLE);
        when(correoService.formularioAgenda(FAMILIA, 5L, null)).thenReturn(desdeCorreo);
        when(correoService.origen(FAMILIA, 5L)).thenReturn(Optional.of(new OrigenCorreo("Función de Navidad", null)));

        mvc.perform(get("/agenda/nueva").param("correo", "5").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Funci&oacute;n de Navidad\"")))
                .andExpect(content().string(containsString("name=\"correo\" value=\"5\"")));

        mvc.perform(post("/agenda").with(sesion())
                        .param("titulo", "Función de Navidad").param("tipo", "COLE").param("fecha", "2026-12-18")
                        .param("correo", "5"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/agenda").with(sesion()).with(csrf())
                        .param("titulo", "Función de Navidad").param("tipo", "COLE").param("fecha", "2026-12-18")
                        .param("correo", "5"))
                .andExpect(redirectedUrl("/conectores"));
        verify(agendaService).crear(eq(FAMILIA), argThat(f -> f.getTitulo().equals("Función de Navidad")), eq(5L));
        verify(correoService).apuntadoDesdeRevision(FAMILIA, 5L, null, "Función de Navidad (18 de diciembre)");
    }

    /** Spec agenda, «Preparar algo tras apuntar». */
    @Test
    void trasApuntarOfrecePrepararAlgo() throws Exception {
        when(agendaService.crear(eq(FAMILIA), any(AgendaForm.class))).thenReturn(40L);
        mvc.perform(post("/agenda").with(sesion()).with(csrf())
                        .param("titulo", "Actuación de Navidad").param("tipo", "COLE").param("fecha", "2026-12-18"))
                .andExpect(flash().attribute("hecho", "Apuntado en la agenda: Actuación de Navidad (18 de diciembre)."))
                .andExpect(flash().attribute("prepararPara", 40L));
    }

    /** Spec agenda, «Preparar algo tras apuntar»: lo que se repite no se ofrece. */
    @Test
    void loQueSeRepiteNoOfrecePreparar() throws Exception {
        mvc.perform(post("/agenda").with(sesion()).with(csrf())
                        .param("titulo", "Natación").param("tipo", "EXTRAESCOLAR").param("fecha", "2026-12-15")
                        .param("repite", "true").param("dias", "TUESDAY"))
                .andExpect(flash().attributeExists("hecho"))
                .andExpect(flash().attributeCount(1));
    }

    /** Spec panel-familia, «Importante desde el formulario». */
    @Test
    void importanteDesdeElFormulario() throws Exception {
        mvc.perform(get("/agenda/nueva").with(sesion()))
                .andExpect(content().string(containsString("name=\"importante\"")));
        mvc.perform(post("/agenda").with(sesion()).with(csrf())
                        .param("titulo", "Pediatra").param("tipo", "MEDICO").param("fecha", "2026-12-16")
                        .param("importante", "true"))
                .andExpect(status().is3xxRedirection());
        verify(agendaService).crear(eq(FAMILIA), argThat(AgendaForm::isImportante));
    }

    /** Spec asistente, «Revisión antes de apuntar»: el formulario se abre relleno con lo entendido. */
    @Test
    void formularioRellenoDesdeElAsistente() throws Exception {
        AgendaForm entendido = new AgendaForm();
        entendido.setTitulo("Tutoría");
        entendido.setTipo(TipoAgenda.COLE);
        entendido.setFecha(LocalDate.of(2026, 12, 17));
        when(asistenteService.formularioAgenda(FAMILIA)).thenReturn(entendido);
        mvc.perform(get("/agenda/nueva").param("asistente", "true").with(sesion()))
                .andExpect(content().string(containsString("value=\"Tutor&iacute;a\"")))
                .andExpect(content().string(containsString("name=\"asistente\" value=\"true\"")));
    }
}
