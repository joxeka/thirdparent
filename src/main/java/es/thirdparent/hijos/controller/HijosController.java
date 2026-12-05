package es.thirdparent.hijos.controller;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;
import es.thirdparent.hijos.dto.HijoForm;
import es.thirdparent.hijos.model.ColorHijo;
import es.thirdparent.hijos.service.BajaHijoService;
import es.thirdparent.hijos.service.ColorOcupadoException;
import es.thirdparent.hijos.service.HijosService;

/** Hijos de la familia: lista, alta, edición y baja. */
@Controller
public class HijosController {

    private final HijosService hijosService;
    private final BajaHijoService bajaHijoService;
    private final ComedorService comedorService;

    public HijosController(HijosService hijosService, BajaHijoService bajaHijoService,
            ComedorService comedorService) {
        this.comedorService = comedorService;
        this.hijosService = hijosService;
        this.bajaHijoService = bajaHijoService;
    }

    @GetMapping("/hijos")
    public String lista(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        model.addAttribute("hijos", hijosService.listar(usuario.familiaId()));
        return "hijos/lista";
    }

    @GetMapping("/hijos/nuevo")
    public String nuevo(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        HijoForm form = new HijoForm();
        form.setColor(hijosService.colorPropuesto(usuario.familiaId()));
        return formulario(usuario, null, form, model);
    }

    @PostMapping("/hijos")
    public String crear(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @ModelAttribute("hijo") HijoForm form, BindingResult errores, Model model) {
        validarComedor(usuario, form, errores);
        if (errores.hasErrors()) {
            return formulario(usuario, null, form, model);
        }
        try {
            Long id = hijosService.crear(usuario.familiaId(), form);
            comedorService.elegir(usuario.familiaId(), id, form.getComedor());
        } catch (ColorOcupadoException e) {
            errores.rejectValue("color", "ocupado", "Ese color ya lo tiene un hermano.");
            return formulario(usuario, null, form, model);
        }
        return "redirect:/hijos";
    }

    @GetMapping("/hijos/{id}/editar")
    public String editar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id, Model model) {
        HijoForm form = hijosService.formulario(usuario.familiaId(), id);
        form.setComedor(comedorService.opcion(usuario.familiaId(), id));
        return formulario(usuario, id, form, model);
    }

    @PostMapping("/hijos/{id}")
    public String actualizar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @Valid @ModelAttribute("hijo") HijoForm form, BindingResult errores, Model model) {
        validarComedor(usuario, form, errores);
        if (errores.hasErrors()) {
            return formulario(usuario, id, form, model);
        }
        try {
            hijosService.actualizar(usuario.familiaId(), id, form);
            comedorService.elegir(usuario.familiaId(), id, form.getComedor());
        } catch (ColorOcupadoException e) {
            errores.rejectValue("color", "ocupado", "Ese color ya lo tiene un hermano.");
            return formulario(usuario, id, form, model);
        }
        return "redirect:/hijos";
    }

    @GetMapping("/hijos/{id}/baja")
    public String confirmarBaja(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            Model model) {
        model.addAttribute("id", id);
        model.addAttribute("nombreHijo", hijosService.nombre(usuario.familiaId(), id));
        model.addAttribute("seBorran", bajaHijoService.cosasQueSeBorran(usuario.familiaId(), id));
        return "hijos/baja";
    }

    @PostMapping("/hijos/{id}/baja")
    public String darDeBaja(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        bajaHijoService.dar(usuario.familiaId(), id);
        return "redirect:/hijos";
    }

    private void validarComedor(UsuarioAutenticado usuario, HijoForm form, BindingResult errores) {
        if (!comedorService.valida(usuario.familiaId(), form.getComedor())) {
            errores.rejectValue("comedor", "desconocido", "Elige una de las opciones.");
        }
    }

    private String formulario(UsuarioAutenticado usuario, Long id, HijoForm form, Model model) {
        model.addAttribute("opcionesComedor", comedorService.opciones(usuario.familiaId()));
        model.addAttribute("hijo", form);
        model.addAttribute("hijoId", id);
        model.addAttribute("colores", ColorHijo.values());
        model.addAttribute("coloresLibres", hijosService.coloresLibres(usuario.familiaId(), id));
        return "hijos/formulario";
    }
}
