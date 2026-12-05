package es.thirdparent.familia.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import es.thirdparent.correo.service.ReglasRemitenteService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;

/** Ajustes de la familia. Su inicio, con la agenda, está en {@link AgendaPorDiasController}. */
@Controller
public class FamiliaController {

    private final ReglasRemitenteService reglasRemitenteService;

    public FamiliaController(ReglasRemitenteService reglasRemitenteService) {
        this.reglasRemitenteService = reglasRemitenteService;
    }

    @GetMapping("/familia/ajustes")
    public String ajustes(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        model.addAttribute("reglas", reglasRemitenteService.listar(usuario.familiaId()));
        return "familia/ajustes";
    }
}
