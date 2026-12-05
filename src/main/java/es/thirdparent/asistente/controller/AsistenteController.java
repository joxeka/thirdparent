package es.thirdparent.asistente.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import es.thirdparent.asistente.dto.Turno;
import es.thirdparent.asistente.model.Pregunta;
import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.cuentas.service.UsuarioAutenticado;

/**
 * «Apuntar hablando». Cada turno es un POST (con CSRF) que devuelve un fragmento HTML con la respuesta del
 * asistente; la ventana del inicio lo añade a la conversación. Solo recibe texto, nunca audio.
 */
@Controller
public class AsistenteController {

    private static final String TURNO = "asistente/turno :: turno";

    private final AsistenteService asistente;

    public AsistenteController(AsistenteService asistente) {
        this.asistente = asistente;
    }

    @PostMapping("/asistente/frase")
    public String frase(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(name = "texto", required = false) String texto, Model model) {
        return turno(model, asistente.frase(familia(usuario), texto));
    }

    @PostMapping("/asistente/respuesta")
    public String respuesta(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(name = "campo") Pregunta campo, @RequestParam(name = "valor") String valor, Model model) {
        return turno(model, asistente.responder(familia(usuario), campo, valor));
    }

    @PostMapping("/asistente/cambiar")
    public String cambiar(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(name = "campo") Pregunta campo, Model model) {
        return turno(model, asistente.cambiar(familia(usuario), campo));
    }

    @PostMapping("/asistente/apuntar")
    public String apuntar(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        return turno(model, asistente.apuntar(familia(usuario)));
    }

    @PostMapping("/asistente/descartar")
    public String descartar(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        familia(usuario);
        return turno(model, asistente.descartar());
    }

    /** El formulario de siempre, relleno con lo entendido. */
    @GetMapping("/asistente/formulario")
    public String formulario(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return asistente.esPendiente(familia(usuario)) ? "redirect:/pendientes/nuevo?asistente=true"
                : "redirect:/agenda/nueva?asistente=true";
    }

    private Long familia(UsuarioAutenticado usuario) {
        if (!asistente.disponible()) {
            throw new NoEncontradoException();
        }
        return usuario.familiaId();
    }

    private static String turno(Model model, Turno turno) {
        model.addAttribute("turno", turno);
        return TURNO;
    }
}
