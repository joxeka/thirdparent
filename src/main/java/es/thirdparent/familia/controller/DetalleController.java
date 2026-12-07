package es.thirdparent.familia.controller;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import es.thirdparent.cuentas.service.UsuarioAutenticado;
import es.thirdparent.familia.service.DetalleService;

/**
 * La ventana de detalle del inicio. Devuelve solo el contenido de la ventana, que el inicio carga sin salir de la
 * página; las acciones de dentro (hecho, material) vuelven aquí para pintarla otra vez.
 */
@Controller
public class DetalleController {

    private final DetalleService detalleService;
    private final Clock reloj;

    public DetalleController(DetalleService detalleService, Clock reloj) {
        this.detalleService = detalleService;
        this.reloj = reloj;
    }

    /** {@code dia} es el día del calendario en que se pulsó, para las cosas que se repiten. */
    @GetMapping("/agenda/{id}/detalle")
    public String cita(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id,
            @RequestParam(name = "dia", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dia,
            Model model) {
        var detalle = detalleService.cita(usuario.familiaId(), id);
        model.addAttribute("detalle", detalle);
        model.addAttribute("dia", dia == null || !detalle.cita().repite() ? detalle.cita().fecha() : dia);
        model.addAttribute("hoy", LocalDate.now(reloj));
        model.addAttribute("volver", "/agenda/" + id + "/detalle" + (dia == null ? "" : "?dia=" + dia));
        return "fragmentos/detalle :: cita";
    }

    @GetMapping("/pendientes/{id}/detalle")
    public String pendiente(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable Long id, Model model) {
        model.addAttribute("detalle", detalleService.pendiente(usuario.familiaId(), id));
        model.addAttribute("hoy", LocalDate.now(reloj));
        model.addAttribute("volver", "/pendientes/" + id + "/detalle");
        return "fragmentos/detalle :: pendiente";
    }
}
