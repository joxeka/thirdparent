package es.thirdparent.familia.dto;

import java.util.List;

import es.thirdparent.agenda.dto.CitaDetalle;
import es.thirdparent.pendientes.dto.PendienteDetalle;
import es.thirdparent.pendientes.dto.PendienteVista;

/** Lo que enseña la ventana de detalle del inicio: una cita o una cosa que preparar, con lo ligado al lado. */
public final class Detalle {

    private Detalle() {
    }

    /** Una cita y lo que hay que preparar para ella: primero lo que falta, por fecha límite; después lo hecho. */
    public record DeCita(CitaDetalle cita, List<PendienteVista> preparar) {

        public long sinHacer() {
            return preparar.stream().filter(p -> !p.hecho()).count();
        }

        public boolean conLigado() {
            return !preparar.isEmpty();
        }
    }

    /** Una cosa que preparar, su cita si está ligada y lo demás que hay que preparar para esa cita. */
    public record DePendiente(PendienteDetalle pendiente, CitaDetalle cita, List<PendienteVista> otras) {

        public boolean conLigado() {
            return cita != null;
        }
    }
}
