package es.thirdparent.familia.dto;

import java.time.LocalDate;
import java.util.List;

import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.pendientes.dto.PendienteVista;

/** Algo marcado como importante: una cosa de la agenda o un pendiente. */
public record Importante(LocalDate fecha, Ocurrencia agenda, PendienteVista pendiente) {

    public boolean esPendiente() {
        return pendiente != null;
    }

    public List<HijoVista> hijos() {
        return esPendiente() ? pendiente.hijos() : agenda.hijos();
    }

    public String titulo() {
        return esPendiente() ? pendiente.titulo() : agenda.titulo();
    }
}
