package es.thirdparent.pendientes.service;

import java.time.LocalDate;

/** La fecha límite es posterior a la de la cosa de la agenda a la que está ligado el pendiente. */
public class FechaLimitePosteriorException extends RuntimeException {

    private final LocalDate fechaCosa;

    public FechaLimitePosteriorException(LocalDate fechaCosa) {
        super("Fecha límite posterior a la de la cosa ligada");
        this.fechaCosa = fechaCosa;
    }

    public LocalDate getFechaCosa() {
        return fechaCosa;
    }
}
