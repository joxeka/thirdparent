package es.thirdparent.familia.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.dto.CitaDetalle;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.familia.dto.Detalle;
import es.thirdparent.pendientes.dto.PendienteDetalle;
import es.thirdparent.pendientes.service.PendientesService;

/** La ventana de detalle del inicio: junta una cita con lo que hay que preparar para ella, o al revés. */
@Service
public class DetalleService {

    private final AgendaService agendaService;
    private final PendientesService pendientesService;

    public DetalleService(AgendaService agendaService, PendientesService pendientesService) {
        this.agendaService = agendaService;
        this.pendientesService = pendientesService;
    }

    /** Una cita de la familia; las que se repiten no tienen nada ligado. */
    @Transactional(readOnly = true)
    public Detalle.DeCita cita(Long familiaId, Long id) {
        CitaDetalle cita = agendaService.detalle(familiaId, id);
        return new Detalle.DeCita(cita, cita.repite() ? List.of() : pendientesService.deCita(familiaId, id));
    }

    /** Una cosa que preparar de la familia; si está ligada, con su cita y lo demás que hay que preparar para ella. */
    @Transactional(readOnly = true)
    public Detalle.DePendiente pendiente(Long familiaId, Long id) {
        PendienteDetalle pendiente = pendientesService.detalle(familiaId, id);
        Long agendaId = pendiente.vista().agendaId();
        if (agendaId == null || !pendiente.vista().tieneCita()) {
            return new Detalle.DePendiente(pendiente, null, List.of());
        }
        return new Detalle.DePendiente(pendiente, agendaService.detalle(familiaId, agendaId),
                pendientesService.deCita(familiaId, agendaId).stream().filter(p -> !p.id().equals(id)).toList());
    }
}
