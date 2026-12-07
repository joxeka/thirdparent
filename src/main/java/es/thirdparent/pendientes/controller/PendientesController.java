package es.thirdparent.pendientes.controller;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import jakarta.validation.Valid;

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

import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.common.web.RutaAgenda;
import es.thirdparent.common.web.Volver;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.FechaLimitePosteriorException;
import es.thirdparent.pendientes.service.PendientesService;

/** Pendientes de la familia: alta, edición, material, hecho e importante. Se ven en la agenda. */
@Controller
public class PendientesController {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("d 'de' MMMM",
            java.util.Locale.forLanguageTag("es-ES"));

    private final PendientesService pendientesService;
    private final AgendaService agendaService;
    private final HijosService hijosService;
    private final CorreoService correoService;
    private final Clock reloj;
    private final AsistenteService asistenteService;

    public PendientesController(PendientesService pendientesService, AgendaService agendaService,
            HijosService hijosService, CorreoService correoService, AsistenteService asistenteService, Clock reloj) {
        this.asistenteService = asistenteService;
        this.reloj = reloj;
        this.pendientesService = pendientesService;
        this.agendaService = agendaService;
        this.hijosService = hijosService;
        this.correoService = correoService;
    }

    /** Los pendientes se ven arriba del inicio, en lo que hay que preparar. */
    @GetMapping("/pendientes")
    public String lista(@RequestParam(name = "hijo", required = false) Long hijo) {
        return hijo == null ? "redirect:/familia#preparar" : "redirect:/familia?hijo=" + hijo + "#preparar";
    }

    @GetMapping("/pendientes/nuevo")
    public String nuevo(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(name = "agenda", required = false) Long agendaId,
            @RequestParam(name = "correo", required = false) Long correoId,
            @RequestParam(name = "sugerencia", required = false) Integer sugerencia,
            @RequestParam(name = "asistente", defaultValue = "false") boolean asistente,
            @RequestParam(name = "volver", required = false) String volver,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model) {
        model.addAttribute("volverA", volverA(volver));
        if (correoId != null) {
            // Desde la revisión de un correo: con lo que sacó la IA, o con el asunto como título.
            PendienteForm form = correoService.formularioPendiente(usuario.familiaId(), correoId, sugerencia);
            return formulario(usuario, null, form, model, correoId, sugerencia);
        }
        if (asistente) {
            // Desde «Apuntar hablando»: lo que entendió el asistente, suelto o para la cita recién apuntada.
            model.addAttribute("asistente", true);
            return formulario(usuario, null, asistenteService.formularioPendiente(usuario.familiaId(), agendaId),
                    model);
        }
        return enVentana(ventana, formulario(usuario, null, pendientesService.nuevo(usuario.familiaId(), agendaId), model));
    }

    @PostMapping("/pendientes")
    public String crear(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @ModelAttribute("pendiente") PendienteForm form, BindingResult errores,
            @RequestParam(name = "correo", required = false) Long correoId,
            @RequestParam(name = "sugerencia", required = false) Integer sugerencia,
            @RequestParam(name = "asistente", defaultValue = "false") boolean asistente,
            @RequestParam(name = "volver", required = false) String volver,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model,
            RedirectAttributes redirect) {
        Long familiaId = usuario.familiaId();
        // La ventana del inicio solo apunta a mano: lo del correo y del asistente va por su página.
        ventana = ventana && correoId == null && !asistente;
        model.addAttribute("volverA", volverA(volver));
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
        try {
            if (ventana) {
                return "redirect:/pendientes/" + pendientesService.crear(familiaId, form) + "/detalle";
            }
            if (correoId == null) {
                pendientesService.crear(familiaId, form);
                if (asistente) {
                    asistenteService.olvidar();
                }
                redirect.addFlashAttribute("hecho", "Apuntado en lo que hay que preparar: " + form.getTitulo()
                        + " (antes del " + DIA.format(form.getFechaLimite()) + ").");
            } else {
                pendientesService.crear(familiaId, form, correoId);
            }
        } catch (FechaLimitePosteriorException e) {
            rechazarFecha(errores, e);
            return enVentana(ventana, formulario(usuario, null, form, model, correoId, sugerencia));
        }
        if (correoId != null) {
            String linea = form.getTitulo() + " (antes del " + DIA.format(form.getFechaLimite()) + ")";
            correoService.apuntadoDesdeRevision(familiaId, correoId, sugerencia, linea);
            redirect.addFlashAttribute("hecho", "Apuntado en pendientes: " + linea + ".");
            return "redirect:/conectores";
        }
        if (volverA(volver) != null) {
            return "redirect:" + volverA(volver);
        }
        return "redirect:" + RutaAgenda.paraPendiente(form.getFechaLimite(), LocalDate.now(reloj));
    }

    @GetMapping("/pendientes/{id}/editar")
    public String editar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @RequestParam(name = "volver", required = false) String volver,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model) {
        model.addAttribute("volverA", volverA(volver));
        return enVentana(ventana, formulario(usuario, id, pendientesService.formulario(usuario.familiaId(), id), model));
    }

    @PostMapping("/pendientes/{id}")
    public String actualizar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @Valid @ModelAttribute("pendiente") PendienteForm form, BindingResult errores,
            @RequestParam(name = "volver", required = false) String volver,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model,
            RedirectAttributes redirect) {
        model.addAttribute("volverA", volverA(volver));
        form.validarCruzado(errores);
        if (errores.hasErrors()) {
            return enVentana(ventana, formulario(usuario, id, form, model));
        }
        try {
            pendientesService.actualizar(usuario.familiaId(), id, form);
        } catch (FechaLimitePosteriorException e) {
            rechazarFecha(errores, e);
            return enVentana(ventana, formulario(usuario, id, form, model));
        }
        if (ventana) {
            return "redirect:/pendientes/" + id + "/detalle";
        }
        redirect.addFlashAttribute("hecho", "Guardado en lo que hay que preparar: " + form.getTitulo()
                + " (antes del " + DIA.format(form.getFechaLimite()) + ").");
        if (volverA(volver) != null) {
            return "redirect:" + volverA(volver);
        }
        return "redirect:" + RutaAgenda.paraPendiente(form.getFechaLimite(), LocalDate.now(reloj));
    }

    /** Vuelta al detalle de una cita, si se llegó desde ella; cualquier otra cosa se ignora. */
    private static String volverA(String volver) {
        return volver != null && volver.matches("/agenda/\\d+/editar") ? volver : null;
    }

    @PostMapping("/pendientes/{id}/hecho")
    public String hecho(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @RequestParam(name = "volver", required = false) String volver) {
        pendientesService.alternarHecho(usuario.familiaId(), id);
        return Volver.a(volver, "/familia");
    }

    @PostMapping("/pendientes/{id}/importante")
    public String importante(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @RequestParam(name = "volver", required = false) String volver) {
        pendientesService.alternarImportante(usuario.familiaId(), id);
        return Volver.a(volver, "/familia");
    }

    @PostMapping("/pendientes/{id}/material/{posicion}")
    public String material(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @PathVariable int posicion, @RequestParam(name = "volver", required = false) String volver) {
        pendientesService.alternarMaterial(usuario.familiaId(), id, posicion);
        return Volver.a(volver, "/familia");
    }

    @PostMapping("/pendientes/{id}/borrar")
    public String borrar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        pendientesService.borrar(usuario.familiaId(), id);
        return "redirect:/familia";
    }

    private static void rechazarFecha(BindingResult errores, FechaLimitePosteriorException e) {
        errores.rejectValue("fechaLimite", "posterior",
                "La fecha límite no puede ser posterior a la de la cosa a la que pertenece (" + DIA.format(e.getFechaCosa())
                        + ").");
    }

    /** En la ventana del inicio, solo el formulario, sin la página alrededor. */
    private static String enVentana(boolean ventana, String vista) {
        return ventana ? "fragmentos/editar :: pendiente" : vista;
    }

    private String formulario(UsuarioAutenticado usuario, Long id, PendienteForm form, Model model) {
        return formulario(usuario, id, form, model, null, null);
    }

    private String formulario(UsuarioAutenticado usuario, Long id, PendienteForm form, Model model,
            Long desdeCorreo, Integer sugerencia) {
        Long familiaId = usuario.familiaId();
        model.addAttribute("pendiente", form);
        model.addAttribute("origen", (id == null ? java.util.Optional.ofNullable(desdeCorreo)
                : pendientesService.correoDe(familiaId, id))
                .flatMap(correoId -> correoService.origen(familiaId, correoId)).orElse(null));
        model.addAttribute("desdeCorreo", id == null ? desdeCorreo : null);
        model.addAttribute("sugerencia", sugerencia);
        model.addAttribute("pendienteId", id);
        model.addAttribute("tipos", TipoPendiente.values());
        model.addAttribute("hijos", hijosService.vistas(usuario.familiaId()));
        model.addAttribute("ligables", agendaService.ligables(usuario.familiaId()));
        return "pendientes/formulario";
    }
}
