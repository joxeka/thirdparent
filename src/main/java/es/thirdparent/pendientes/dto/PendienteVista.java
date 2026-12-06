package es.thirdparent.pendientes.dto;

import java.time.LocalDate;
import java.util.List;

import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.pendientes.dto.Plazos.Urgencia;
import es.thirdparent.pendientes.model.TipoPendiente;

/**
 * Un pendiente listo para enseñar, con su avance de material, si está vencido y, si va ligado a una cosa de la
 * agenda, su título y su fecha.
 */
public record PendienteVista(Long id, String titulo, TipoPendiente tipo, LocalDate fechaLimite, boolean hecho,
        boolean importante, boolean vencido, List<HijoVista> hijos, List<MaterialVista> materiales,
        String agendaTitulo, Long agendaId, LocalDate agendaFecha) {

    /** Sin la fecha de la cosa de la agenda, cuando no hace falta enseñarla. */
    public PendienteVista(Long id, String titulo, TipoPendiente tipo, LocalDate fechaLimite, boolean hecho,
            boolean importante, boolean vencido, List<HijoVista> hijos, List<MaterialVista> materiales,
            String agendaTitulo, Long agendaId) {
        this(id, titulo, tipo, fechaLimite, hecho, importante, vencido, hijos, materiales, agendaTitulo, agendaId,
                null);
    }

    /** Sin cosa de la agenda ligada, o cuando no hace falta saber cuál es. */
    public PendienteVista(Long id, String titulo, TipoPendiente tipo, LocalDate fechaLimite, boolean hecho,
            boolean importante, boolean vencido, List<HijoVista> hijos, List<MaterialVista> materiales,
            String agendaTitulo) {
        this(id, titulo, tipo, fechaLimite, hecho, importante, vencido, hijos, materiales, agendaTitulo, null, null);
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

    public boolean tieneCita() {
        return agendaTitulo != null;
    }

    /** Días que faltan hasta la fecha límite; negativos si ya pasó. */
    public long diasQueFaltan(LocalDate hoy) {
        return java.time.temporal.ChronoUnit.DAYS.between(hoy, fechaLimite);
    }

    public Urgencia urgencia(LocalDate hoy) {
        return Plazos.urgencia(hoy, fechaLimite);
    }

    /** El aviso de plazo de la nota: «Vencido hace 2 días», «Vence hoy», «Vence mañana», «Vence en 6 días». */
    public String plazo(LocalDate hoy) {
        String falta = Plazos.falta(hoy, fechaLimite);
        return fechaLimite.isBefore(hoy) ? "Vencido " + falta : "Vence " + falta;
    }
}
