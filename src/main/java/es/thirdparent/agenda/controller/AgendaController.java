package es.thirdparent.agenda.controller;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.common.web.RutaAgenda;
import es.thirdparent.common.web.Volver;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.service.PendientesService;

/** Cosas de la agenda: alta, edición, borrado e importante. La vista por días está en el panel de la familia. */
@Controller
public class AgendaController {

    private static final Map<DayOfWeek, String> DIAS = new LinkedHashMap<>();
    private static final java.time.format.DateTimeFormatter DIA_MES = java.time.format.DateTimeFormatter
            .ofPattern("d 'de' MMMM", java.util.Locale.forLanguageTag("es-ES"));

    static {
        java.util.Locale es = java.util.Locale.forLanguageTag("es-ES");
        for (DayOfWeek d : DayOfWeek.values()) {
            DIAS.put(d, d.getDisplayName(TextStyle.SHORT_STANDALONE, es));
        }
    }

    private final AgendaService agendaService;
    private final HijosService hijosService;
    private final Clock reloj;
    private final CorreoService correoService;
    private final AsistenteService asistenteService;
    private final PendientesService pendientesService;

    public AgendaController(AgendaService agendaService, HijosService hijosService, Clock reloj,
            CorreoService correoService, AsistenteService asistenteService, PendientesService pendientesService) {
        this.pendientesService = pendientesService;
        this.asistenteService = asistenteService;
        this.agendaService = agendaService;
        this.hijosService = hijosService;
        this.reloj = reloj;
        this.correoService = correoService;
    }

    @GetMapping("/agenda/nueva")
    public String nueva(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(name = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(name = "correo", required = false) Long correoId,
            @RequestParam(name = "sugerencia", required = false) Integer sugerencia,
            @RequestParam(name = "asistente", defaultValue = "false") boolean asistente,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model) {
        if (correoId != null) {
            // Desde la revisión de un correo: con lo que sacó la IA, o con el asunto como título.
            AgendaForm form = correoService.formularioAgenda(usuario.familiaId(), correoId, sugerencia);
            return formulario(usuario, null, form, model, correoId, sugerencia);
        }
        if (asistente) {
            // Desde «Apuntar hablando»: con lo que entendió el asistente.
            AgendaForm form = asistenteService.formularioAgenda(usuario.familiaId());
            if (form.getFecha() == null) {
                form.setFecha(LocalDate.now(reloj));
            }
            model.addAttribute("asistente", true);
            return formulario(usuario, null, form, model);
        }
        AgendaForm form = new AgendaForm();
        form.setFecha(fecha == null ? LocalDate.now(reloj) : fecha);
        return enVentana(ventana, formulario(usuario, null, form, model));
    }

    @PostMapping("/agenda")
    public String crear(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @ModelAttribute("cosa") AgendaForm form, BindingResult errores,
            @RequestParam(name = "correo", required = false) Long correoId,
            @RequestParam(name = "sugerencia", required = false) Integer sugerencia,
            @RequestParam(name = "asistente", defaultValue = "false") boolean asistente,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model,
            RedirectAttributes redirect) {
        Long familiaId = usuario.familiaId();
        // La ventana del inicio solo apunta a mano: lo del correo y del asistente va por su página.
        ventana = ventana && correoId == null && !asistente;
        if (asistente) {
            model.addAttribute("asistente", true);
        }
        if (correoId != null && correoService.origen(familiaId, correoId).isEmpty()) {
            throw new NoEncontradoException();
        }
        form.validarCruzado(errores);
        if (errores.hasErrors()) {
            return enVentana(ventana, formulario(usuario, null, form, model, correoId, sugerencia));
        }
        if (ventana) {
            return "redirect:/agenda/" + agendaService.crear(familiaId, form) + "/detalle";
        }
        if (correoId == null) {
            Long id = agendaService.crear(familiaId, form);
            redirect.addFlashAttribute("hecho", "Apuntado en la agenda: " + form.getTitulo() + " ("
                    + DIA_MES.format(form.getFecha()) + ").");
            if (!form.isRepite()) {
                redirect.addFlashAttribute("prepararPara", id);
            }
            if (asistente) {
                if (!form.isRepite() && asistenteService.quedaPreparacion(familiaId)) {
                    redirect.addFlashAttribute("prepararAsistente", true);
                } else {
                    asistenteService.olvidar();
                }
            }
        } else {
            agendaService.crear(familiaId, form, correoId);
        }
        if (correoId != null) {
            String linea = form.getTitulo() + " (" + DIA_MES.format(form.getFecha()) + ")";
            correoService.apuntadoDesdeRevision(familiaId, correoId, sugerencia, linea);
            redirect.addFlashAttribute("hecho", "Apuntado en la agenda: " + linea + ".");
            return "redirect:/conectores";
        }
        return "redirect:" + RutaAgenda.para(form.getFecha(), LocalDate.now(reloj));
    }

    @GetMapping("/agenda/{id}/editar")
    public String editar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model) {
        return enVentana(ventana, formulario(usuario, id, agendaService.formulario(usuario.familiaId(), id), model));
    }

    @PostMapping("/agenda/{id}")
    public String actualizar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @Valid @ModelAttribute("cosa") AgendaForm form, BindingResult errores,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model,
            RedirectAttributes redirect) {
        form.validarCruzado(errores);
        if (errores.hasErrors()) {
            return enVentana(ventana, formulario(usuario, id, form, model));
        }
        agendaService.actualizar(usuario.familiaId(), id, form);
        if (ventana) {
            return "redirect:/agenda/" + id + "/detalle";
        }
        redirect.addFlashAttribute("hecho", "Guardado en la agenda: " + form.getTitulo() + " ("
                + DIA_MES.format(form.getFecha()) + ").");
        return "redirect:" + RutaAgenda.para(form.getFecha(), LocalDate.now(reloj));
    }

    @PostMapping("/agenda/{id}/borrar")
    public String borrar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        agendaService.borrar(usuario.familiaId(), id);
        return "redirect:/familia";
    }

    @PostMapping("/agenda/{id}/importante")
    public String importante(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @RequestParam(name = "volver", required = false) String volver) {
        agendaService.alternarImportante(usuario.familiaId(), id);
        return Volver.a(volver, "/familia");
    }

    /** En la ventana del inicio, solo el formulario, sin la página alrededor. */
    private static String enVentana(boolean ventana, String vista) {
        return ventana ? "fragmentos/editar :: cita" : vista;
    }

    private String formulario(UsuarioAutenticado usuario, Long id, AgendaForm form, Model model) {
        return formulario(usuario, id, form, model, null, null);
    }

    private String formulario(UsuarioAutenticado usuario, Long id, AgendaForm form, Model model, Long desdeCorreo,
            Integer sugerencia) {
        Long familiaId = usuario.familiaId();
        model.addAttribute("cosa", form);
        model.addAttribute("origen", (id == null ? java.util.Optional.ofNullable(desdeCorreo)
                : agendaService.correoDe(familiaId, id))
                .flatMap(correoId -> correoService.origen(familiaId, correoId)).orElse(null));
        model.addAttribute("desdeCorreo", id == null ? desdeCorreo : null);
        model.addAttribute("sugerencia", sugerencia);
        model.addAttribute("cosaId", id);
        model.addAttribute("tipos", TipoAgenda.values());
        model.addAttribute("hijos", hijosService.vistas(usuario.familiaId()));
        model.addAttribute("diasSemana", DIAS);
        if (id != null) {
            // En el detalle de una cita, lo que hay que preparar para ella.
            model.addAttribute("preparar", pendientesService.deCita(familiaId, id));
            model.addAttribute("hoy", LocalDate.now(reloj));
            model.addAttribute("volver", "/agenda/" + id + "/editar");
        }
        return "agenda/formulario";
    }
}
