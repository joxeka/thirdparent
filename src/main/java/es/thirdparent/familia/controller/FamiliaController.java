package es.thirdparent.familia.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import es.thirdparent.cuentas.service.UsuarioAutenticado;

/** Inicio de la familia con sesión iniciada. */
@Controller
public class FamiliaController {

    @GetMapping("/familia")
    public String inicio(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        model.addAttribute("nombre", usuario.nombre());
        return "familia/inicio";
    }
}
