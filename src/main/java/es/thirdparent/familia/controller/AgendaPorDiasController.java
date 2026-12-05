package es.thirdparent.familia.controller;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.common.web.RutaAgenda;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;
import es.thirdparent.familia.dto.AgendaPorDias.Que;
import es.thirdparent.familia.service.AgendaPorDiasService;
import es.thirdparent.familia.service.PanelFamiliaService;
import es.thirdparent.hijos.service.HijosService;

/**
 * El inicio de la familia, que es su agenda: lo importante y, día a día, lo que pasa y lo que hay que preparar, unos
 * días cada vez.
 */
@Controller
public class AgendaPorDiasController {

    private final AgendaPorDiasService agendaPorDiasService;
    private final PanelFamiliaService panelFamiliaService;
    private final HijosService hijosService;
    private final CorreoService correoService;
    private final AsistenteService asistenteService;
    private final Clock reloj;

    public AgendaPorDiasController(AgendaPorDiasService agendaPorDiasService,
            PanelFamiliaService panelFamiliaService, HijosService hijosService, CorreoService correoService,
            AsistenteService asistenteService, Clock reloj) {
        this.agendaPorDiasService = agendaPorDiasService;
        this.panelFamiliaService = panelFamiliaService;
        this.hijosService = hijosService;
        this.correoService = correoService;
        this.asistenteService = asistenteService;
        this.reloj = reloj;
    }

    @GetMapping("/familia")
    public String inicio(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hijo", required = false) Long hijo,
            @RequestParam(name = "que", required = false) String que, Model model) {
        Long familiaId = usuario.familiaId();
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate inicio = desde == null ? hoy : desde;
        var hijos = hijosService.vistas(familiaId);
        // Un hijo que no es de la familia se ignora y se ve todo.
        Long filtro = hijos.stream().anyMatch(h -> h.id().equals(hijo)) ? hijo : null;
        Que ver = Que.de(que);
        model.addAttribute("agenda", agendaPorDiasService.ver(familiaId, inicio, filtro, ver));
        model.addAttribute("hoy", hoy);
        model.addAttribute("hijos", hijos);
        model.addAttribute("hijoFiltrado", filtro);
        model.addAttribute("anterior", inicio.minusDays(RutaAgenda.DIAS));
        model.addAttribute("siguiente", inicio.plusDays(RutaAgenda.DIAS));
        Enlaces enlaces = new Enlaces(inicio.equals(hoy) ? null : inicio, filtro, ver, hoy);
        model.addAttribute("enlaces", enlaces);
        model.addAttribute("volver", enlaces.actual());
        model.addAttribute("nombre", usuario.nombre());
        model.addAttribute("importantes", panelFamiliaService.importantes(familiaId, filtro));
        model.addAttribute("avisosCorreo", correoService.avisos(familiaId));
        model.addAttribute("asistente", asistenteService.disponible());
        return "familia/inicio";
    }

    /** La agenda ya es el inicio: las direcciones de antes llevan allí con lo que se estaba viendo. */
    @GetMapping("/agenda")
    public String agenda(
            @RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hijo", required = false) Long hijo,
            @RequestParam(name = "que", required = false) String que) {
        return "redirect:" + ruta(desde, hijo, Que.de(que));
    }

    /** Direcciones del inicio que cambian una cosa de lo que se ve y conservan las demás. */
    public record Enlaces(LocalDate desde, Long hijo, Que que, LocalDate hoy) {

        public String actual() {
            return ruta(desde, hijo, que);
        }

        public String conHijo(Long otro) {
            return ruta(desde, otro, que);
        }

        public String conQue(String otro) {
            return ruta(desde, hijo, Que.de(otro));
        }

        public String desdeDia(LocalDate otro) {
            return ruta(otro == null || otro.equals(hoy) ? null : otro, hijo, que);
        }
    }

    /** La dirección del inicio con lo que se está viendo, para volver a ella tras una acción. */
    static String ruta(LocalDate desde, Long hijo, Que que) {
        List<String> params = new ArrayList<>();
        if (desde != null) {
            params.add("desde=" + desde);
        }
        if (hijo != null) {
            params.add("hijo=" + hijo);
        }
        if (que != Que.TODO) {
            params.add("que=" + que.param());
        }
        return params.isEmpty() ? "/familia" : "/familia?" + String.join("&", params);
    }
}
