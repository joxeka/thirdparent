package es.thirdparent.correo.controller;

import java.util.List;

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

import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.correo.dto.ConexionForm;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.correo.service.CredencialesRechazadasException;
import es.thirdparent.correo.service.EtiquetaDesconocidaException;
import es.thirdparent.correo.service.FuenteNoDisponibleException;
import es.thirdparent.correo.service.LecturaCorreoService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;

/**
 * El correo del cole: conectar el buzón, elegir la etiqueta, ver el historial y lo que queda por revisar. Se ve como
 * la sección Correo de la página de conectores; {@code /correo} queda como dirección antigua que lleva a ella.
 */
@Controller
public class CorreoController {

    private static final String AVISO = "aviso";

    private final CorreoService correoService;
    private final LecturaCorreoService lectura;

    public CorreoController(CorreoService correoService, LecturaCorreoService lectura) {
        this.correoService = correoService;
        this.lectura = lectura;
    }

    @GetMapping("/correo")
    public String direccionAntigua() {
        return "redirect:/conectores";
    }

    @GetMapping("/conectores")
    public String inicio(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        if (!model.containsAttribute("conexion")) {
            model.addAttribute("conexion", new ConexionForm());
        }
        return pagina(usuario.familiaId(), model);
    }

    @PostMapping("/correo/conectar")
    public String conectar(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @ModelAttribute("conexion") ConexionForm form, BindingResult errores, Model model) {
        disponible();
        if (!errores.hasErrors()) {
            try {
                correoService.conectar(usuario.familiaId(), form.getDireccion(), form.getContrasena());
                return "redirect:/correo/etiqueta";
            } catch (CredencialesRechazadasException e) {
                errores.reject("rechazada", "Google no ha aceptado los datos. Revisa la dirección y la contraseña "
                        + "de aplicación (no es la contraseña normal de Gmail).");
            } catch (FuenteNoDisponibleException e) {
                errores.reject("sinGmail", "No se ha podido hablar con Gmail. Prueba otra vez en un rato.");
            }
        }
        form.olvidarContrasena();
        return pagina(usuario.familiaId(), model);
    }

    @GetMapping("/correo/etiqueta")
    public String etiquetas(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model,
            RedirectAttributes redirect) {
        disponible();
        Long familiaId = usuario.familiaId();
        var buzon = correoService.buzon(familiaId).orElseThrow(NoEncontradoException::new);
        List<String> etiquetas;
        try {
            etiquetas = correoService.etiquetas(familiaId);
        } catch (CredencialesRechazadasException e) {
            return "redirect:/conectores";
        } catch (FuenteNoDisponibleException e) {
            redirect.addFlashAttribute(AVISO, "No se ha podido hablar con Gmail. Prueba otra vez en un rato.");
            return "redirect:/conectores";
        }
        model.addAttribute("buzon", buzon);
        model.addAttribute("etiquetas", etiquetas);
        return "correo/etiqueta";
    }

    @PostMapping("/correo/etiqueta")
    public String elegirEtiqueta(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(required = false) String etiqueta, RedirectAttributes redirect) {
        disponible();
        try {
            correoService.elegirEtiqueta(usuario.familiaId(), etiqueta);
        } catch (EtiquetaDesconocidaException e) {
            redirect.addFlashAttribute(AVISO, "Elige una de las etiquetas de tu buzón.");
            return "redirect:/correo/etiqueta";
        } catch (CredencialesRechazadasException e) {
            return "redirect:/conectores";
        } catch (FuenteNoDisponibleException e) {
            redirect.addFlashAttribute(AVISO, "No se ha podido hablar con Gmail. Prueba otra vez en un rato.");
            return "redirect:/conectores";
        }
        lectura.leerEnSegundoPlano(usuario.familiaId());
        redirect.addFlashAttribute("hecho", "Listo. Estoy leyendo los correos de «" + etiqueta
                + "» de los últimos días; en unos minutos verás aquí lo que se ha apuntado.");
        return "redirect:/conectores";
    }

    @PostMapping("/correo/leer")
    public String leer(@AuthenticationPrincipal UsuarioAutenticado usuario, RedirectAttributes redirect) {
        disponible();
        boolean empezada = lectura.leerEnSegundoPlano(usuario.familiaId());
        redirect.addFlashAttribute("hecho", empezada
                ? "Leyendo tu correo. Recarga la página en un momento para ver lo nuevo."
                : "Ya estaba leyendo tu correo. Recarga la página en un momento.");
        return "redirect:/conectores";
    }

    @PostMapping("/correo/desconectar")
    public String desconectar(@AuthenticationPrincipal UsuarioAutenticado usuario, RedirectAttributes redirect) {
        correoService.desconectar(usuario.familiaId());
        redirect.addFlashAttribute("hecho", "Buzón desconectado. Lo que se apuntó desde tus correos sigue ahí.");
        return "redirect:/conectores";
    }

    /** Un correo por revisar entero: en la ventana de /conectores o, sin JavaScript, en su propia página. */
    @GetMapping("/correo/{id}/revision")
    public String revision(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model) {
        disponible();
        model.addAttribute("c", correoService.revision(usuario.familiaId(), id));
        return ventana ? "correo/revision :: ventana" : "correo/revision";
    }

    /** Un correo del historial entero, igual que uno por revisar pero sin sus acciones. */
    @GetMapping("/correo/{id}")
    public String correo(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @RequestParam(name = "ventana", defaultValue = "false") boolean ventana, Model model) {
        disponible();
        model.addAttribute("c", correoService.correo(usuario.familiaId(), id));
        return ventana ? "correo/revision :: ventana" : "correo/revision";
    }

    @PostMapping("/correo/{id}/revisado")
    public String revisado(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id) {
        correoService.darPorRevisado(usuario.familiaId(), id);
        return "redirect:/conectores";
    }

    @PostMapping("/correo/{id}/reintentar")
    public String reintentar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            RedirectAttributes redirect) {
        disponible();
        lectura.reintentarEnSegundoPlano(usuario.familiaId(), id);
        redirect.addFlashAttribute("hecho", "Volviendo a leer el correo. Recarga la página en un momento.");
        return "redirect:/conectores";
    }

    private String pagina(Long familiaId, Model model) {
        boolean disponible = correoService.disponible();
        model.addAttribute("disponible", disponible);
        if (disponible) {
            model.addAttribute("buzon", correoService.buzon(familiaId).orElse(null));
            model.addAttribute("porRevisar", correoService.porRevisar(familiaId));
            model.addAttribute("historial", correoService.historial(familiaId));
            model.addAttribute("leyendo", lectura.leyendo(familiaId));
        }
        return "conectores/inicio";
    }

    private void disponible() {
        if (!correoService.disponible()) {
            throw new NoEncontradoException();
        }
    }
}
