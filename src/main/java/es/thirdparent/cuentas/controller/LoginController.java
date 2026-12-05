package es.thirdparent.cuentas.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Página de inicio de sesión; el formulario lo procesa Spring Security. */
@Controller
public class LoginController {

    @GetMapping("/login")
    public String login() {
        return "cuentas/login";
    }
}
