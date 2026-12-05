package es.thirdparent.pendientes.dto;

import java.time.LocalDate;
import java.util.List;

import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.pendientes.model.TipoPendiente;

/** Un pendiente listo para enseñar, con su avance de material y si está vencido. */
public record PendienteVista(Long id, String titulo, TipoPendiente tipo, LocalDate fechaLimite, boolean hecho,
        boolean importante, boolean vencido, List<HijoVista> hijos, List<MaterialVista> materiales,
        String agendaTitulo, Long agendaId) {

    /** Sin cosa de la agenda ligada, o cuando no hace falta saber cuál es. */
    public PendienteVista(Long id, String titulo, TipoPendiente tipo, LocalDate fechaLimite, boolean hecho,
            boolean importante, boolean vencido, List<HijoVista> hijos, List<MaterialVista> materiales,
            String agendaTitulo) {
        this(id, titulo, tipo, fechaLimite, hecho, importante, vencido, hijos, materiales, agendaTitulo, null);
    }

    public record MaterialVista(int posicion, String texto, boolean comprado) {
    }

    public long comprados() {
        return materiales.stream().filter(MaterialVista::comprado).count();
    }

    public boolean tieneMaterial() {
        return !materiales.isEmpty();
    }

    /** Lo comprado, en tanto por ciento, para la barra de avance. */
    public long porcientoComprado() {
        return materiales.isEmpty() ? 0 : comprados() * 100 / materiales.size();
    }

    public boolean esDe(Long hijoId) {
        return hijos.isEmpty() || hijos.stream().anyMatch(h -> h.id().equals(hijoId));
    }
}
