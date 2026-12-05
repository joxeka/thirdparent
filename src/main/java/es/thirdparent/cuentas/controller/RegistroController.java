package es.thirdparent.cuentas.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import es.thirdparent.cuentas.dto.RegistroForm;
import es.thirdparent.cuentas.service.CorreoYaRegistradoException;
import es.thirdparent.cuentas.service.RegistroService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;

/** Registro de una familia nueva. Tras el alta, la sesión se inicia sola. */
@Controller
public class RegistroController {

    private final RegistroService registroService;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityContextHolderStrategy contextos = SecurityContextHolder.getContextHolderStrategy();

    public RegistroController(RegistroService registroService, SecurityContextRepository securityContextRepository) {
        this.registroService = registroService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/registro")
    public String formulario(Model model) {
        model.addAttribute("registro", new RegistroForm());
        return "cuentas/registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registro") RegistroForm registro, BindingResult errores,
            Model model, HttpServletRequest request, HttpServletResponse response) {
        if (errores.hasErrors()) {
            registro.setContrasena(null);
            return "cuentas/registro";
        }
        UsuarioAutenticado usuario;
        try {
            usuario = registroService.registrar(registro);
        } catch (CorreoYaRegistradoException e) {
            registro.setContrasena(null);
            model.addAttribute("correoRepetido", true);
            return "cuentas/registro";
        }
        iniciarSesion(usuario, request, response);
        return "redirect:/familia";
    }

    private void iniciarSesion(UsuarioAutenticado usuario, HttpServletRequest request,
            HttpServletResponse response) {
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext contexto = contextos.createEmptyContext();
        contexto.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.getAuthorities()));
        contextos.setContext(contexto);
        securityContextRepository.saveContext(contexto, request, response);
    }
}
