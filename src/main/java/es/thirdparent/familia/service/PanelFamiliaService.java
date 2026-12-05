package es.thirdparent.familia.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.familia.dto.Importante;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.service.PendientesService;

/** Lo que el inicio de la familia enseña encima de su agenda: lo importante. No tiene datos propios. */
@Service
public class PanelFamiliaService {

    /** Hasta dónde se buscan cosas importantes de la agenda. */
    private static final int DIAS_IMPORTANTES = 90;

    private final AgendaService agendaService;
    private final PendientesService pendientesService;
    private final Clock reloj;

    public PanelFamiliaService(AgendaService agendaService, PendientesService pendientesService, Clock reloj) {
        this.agendaService = agendaService;
        this.pendientesService = pendientesService;
        this.reloj = reloj;
    }

    /**
     * Agenda importante de hoy en adelante (cada serie, solo su próxima aparición) y pendientes importantes sin
     * hacer, por fecha.
     *
     * @param hijoId hijo por el que filtrar, ya comprobado que es de la familia, o {@code null} para todo
     */
    @Transactional(readOnly = true)
    public List<Importante> importantes(Long familiaId, Long hijoId) {
        LocalDate hoy = LocalDate.now(reloj);
        List<Importante> lista = new ArrayList<>();
        Set<Long> vistas = new HashSet<>();
        for (Ocurrencia o : agendaService.ocurrencias(familiaId, hoy, hoy.plusDays(DIAS_IMPORTANTES))) {
            if (o.importante() && (hijoId == null || o.esDe(hijoId)) && vistas.add(o.id())) {
                lista.add(new Importante(o.fecha(), o, null));
            }
        }
        for (PendienteVista p : pendientesService.sinHacer(familiaId)) {
            if (p.importante() && (hijoId == null || p.esDe(hijoId))) {
                lista.add(new Importante(p.fechaLimite(), null, p));
            }
        }
        lista.sort(Comparator.comparing(Importante::fecha));
        return lista;
    }
}
