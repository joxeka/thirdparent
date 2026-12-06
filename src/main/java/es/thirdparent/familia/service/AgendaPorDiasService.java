package es.thirdparent.familia.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.comedor.dto.ComidaDelDia;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.familia.dto.ParaPreparar;
import es.thirdparent.familia.dto.Semana;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.service.PendientesService;

/** El inicio de la familia: todo lo que hay que preparar, por plazo, y la agenda de la semana como calendario. */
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

    /** La semana de lunes a domingo que contiene ese día, con las citas, lo que hay que preparar para cada una y el comedor. */
    @Transactional(readOnly = true)
    public Semana semana(Long familiaId, LocalDate dia, Long hijoId) {
        LocalDate lunes = dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate domingo = lunes.plusDays(6);
        List<Ocurrencia> cosas = agendaService.ocurrencias(familiaId, lunes, domingo).stream()
                .filter(o -> hijoId == null || o.esDe(hijoId)).toList();
        Map<Long, List<PendienteVista>> preparar = pendientesService.sinHacer(familiaId).stream()
                .filter(p -> p.agendaId() != null)
                .collect(Collectors.groupingBy(PendienteVista::agendaId));
        Map<LocalDate, ComidaDelDia> comidas = comedorService.comidas(familiaId, lunes, domingo, hijoId);
        List<Semana.Dia> dias = lunes.datesUntil(domingo.plusDays(1)).map(d -> new Semana.Dia(d,
                cosas.stream().filter(o -> o.fecha().equals(d))
                        .map(o -> new Semana.Evento(o, preparar.getOrDefault(o.id(), List.of()))).toList(),
                comidas.get(d))).toList();
        return new Semana(lunes, dias);
    }

    /** Todo lo que hay que preparar, sin límite de días, y lo preparado hace poco; con el filtro por hijo. */
    @Transactional(readOnly = true)
    public ParaPreparar paraPreparar(Long familiaId, Long hijoId) {
        LocalDate hoy = LocalDate.now(reloj);
        List<PendienteVista> sinHacer = pendientesService.sinHacer(familiaId).stream()
                .filter(p -> hijoId == null || p.esDe(hijoId))
                .sorted(Comparator.comparing(PendienteVista::fechaLimite)
                        .thenComparing(PendienteVista::importante, Comparator.reverseOrder()))
                .toList();
        List<PendienteVista> hechos = pendientesService.hechosEntre(familiaId, hoy.minusDays(7), hoy.plusDays(60))
                .stream().filter(p -> hijoId == null || p.esDe(hijoId)).toList();
        return new ParaPreparar(sinHacer, hechos);
    }
}
