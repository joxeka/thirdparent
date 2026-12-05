package es.thirdparent.familia.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.comedor.dto.ComidaDelDia;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.common.web.RutaAgenda;
import es.thirdparent.familia.dto.AgendaPorDias;
import es.thirdparent.familia.dto.AgendaPorDias.Que;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.service.PendientesService;

/** Junta la agenda y los pendientes de la familia en una sola vista por días. */
@Service
public class AgendaPorDiasService {

    private final AgendaService agendaService;
    private final PendientesService pendientesService;
    private final Clock reloj;
    private final ComedorService comedorService;

    public AgendaPorDiasService(AgendaService agendaService, PendientesService pendientesService, Clock reloj,
            ComedorService comedorService) {
        this.comedorService = comedorService;
        this.agendaService = agendaService;
        this.pendientesService = pendientesService;
        this.reloj = reloj;
    }

    /**
     * @param desde primer día, o {@code null} para hoy
     * @param hijoId hijo por el que filtrar, o {@code null} para todos; lo de toda la familia sale siempre
     */
    @Transactional(readOnly = true)
    public AgendaPorDias ver(Long familiaId, LocalDate desde, Long hijoId, Que que) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate inicio = desde == null ? hoy : desde;
        LocalDate hasta = inicio.plusDays(RutaAgenda.DIAS - 1L);
        var cosas = que.pasa() ? agendaService.ocurrencias(familiaId, inicio, hasta).stream()
                .filter(o -> hijoId == null || o.esDe(hijoId)).toList() : List.<Ocurrencia>of();
        List<PendienteVista> sinHacer = pendientesService.sinHacer(familiaId);
        List<PendienteVista> tareas = sinHacer.stream().filter(p -> hijoId == null || p.esDe(hijoId))
                .filter(p -> !p.fechaLimite().isBefore(inicio) || inicio.equals(hoy)).toList();
        List<PendienteVista> hechos = que.preparar() ? pendientesService.hechosEntre(familiaId, inicio, hasta)
                .stream().filter(p -> hijoId == null || p.esDe(hijoId)).toList() : List.of();
        var comidas = que.pasa() ? comedorService.comidas(familiaId, inicio, hasta, hijoId)
                : Map.<LocalDate, ComidaDelDia>of();
        return AgendaPorDias.componer(hoy, inicio, RutaAgenda.DIAS, que, cosas, tareas, sinHacer, hechos, comidas);
    }
}
