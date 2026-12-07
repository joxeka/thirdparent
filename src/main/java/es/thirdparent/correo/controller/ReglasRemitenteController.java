package es.thirdparent.correo.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.thirdparent.correo.dto.ReglaForm;
import es.thirdparent.correo.service.ReglasRemitenteService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;
import es.thirdparent.hijos.service.HijosService;

/** De quién son los correos de un remitente: se dice desde un correo del historial y se borra en los ajustes. */
@Controller
public class ReglasRemitenteController {

    private final ReglasRemitenteService reglas;
    private final HijosService hijosService;

    public ReglasRemitenteController(ReglasRemitenteService reglas, HijosService hijosService) {
        this.reglas = reglas;
        this.hijosService = hijosService;
    }

    @GetMapping("/correo/{id}/regla")
    public String formulario(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            Model model) {
        return formulario(usuario, id, reglas.formulario(usuario.familiaId(), id), false, model);
    }

    @PostMapping("/correo/{id}/regla")
    public String guardar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @ModelAttribute("regla") ReglaForm form, Model model, RedirectAttributes redirect) {
        Long familiaId = usuario.familiaId();
        if (!reglas.guardar(familiaId, id, form)) {
            return formulario(usuario, id, form, true, model);
        }
        redirect.addFlashAttribute("hecho", "Recordado: los siguientes correos de "
                + reglas.remitenteDe(familiaId, id) + " se apuntarán para quien has dicho.");
        return "redirect:/conectores";
    }

    @PostMapping("/correo/reglas/{id}/borrar")
    public String borrar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            RedirectAttributes redirect) {
        reglas.borrar(usuario.familiaId(), id);
        redirect.addFlashAttribute("hecho", "Regla borrada.");
        return "redirect:/familia/ajustes";
    }

    private String formulario(UsuarioAutenticado usuario, Long id, ReglaForm form, boolean sinQuien, Model model) {
        Long familiaId = usuario.familiaId();
        model.addAttribute("regla", form);
        model.addAttribute("correoId", id);
        model.addAttribute("remitente", reglas.remitenteDe(familiaId, id));
        model.addAttribute("hijos", hijosService.vistas(familiaId));
        model.addAttribute("sinQuien", sinQuien);
        return "correo/regla";
    }
}
