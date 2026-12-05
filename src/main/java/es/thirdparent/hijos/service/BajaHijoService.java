package es.thirdparent.hijos.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.hijos.repository.HijoRepository;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Baja de un hijo: borra lo que estaba apuntado solo para él y después al hijo; lo compartido con hermanos se
 * queda para ellos. Va aparte de HijosService para que agenda y pendientes puedan depender de los hijos sin ciclo.
 */
@Service
public class BajaHijoService {

    private final HijosService hijosService;
    private final AgendaService agendaService;
    private final PendientesService pendientesService;
    private final HijoRepository hijos;

    public BajaHijoService(HijosService hijosService, AgendaService agendaService,
            PendientesService pendientesService, HijoRepository hijos) {
        this.hijosService = hijosService;
        this.agendaService = agendaService;
        this.pendientesService = pendientesService;
        this.hijos = hijos;
    }

    /** Cuántas cosas se borrarían con el hijo, para la confirmación. */
    @Transactional(readOnly = true)
    public int cosasQueSeBorran(Long familiaId, Long hijoId) {
        hijosService.buscar(familiaId, hijoId);
        return agendaService.contarSoloDeHijo(familiaId, hijoId) + pendientesService.contarSoloDeHijo(familiaId, hijoId);
    }

    @Transactional
    public void dar(Long familiaId, Long hijoId) {
        var hijo = hijosService.buscar(familiaId, hijoId);
        agendaService.quitarHijo(familiaId, hijoId);
        pendientesService.quitarHijo(familiaId, hijoId);
        hijos.delete(hijo);
    }
}
