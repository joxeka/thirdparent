package es.thirdparent.comedor.dto;

import java.time.LocalDate;

/** Lo que se ha guardado de un menú leído: su nombre, cuántos días y desde cuándo hasta cuándo. */
public record MenuGuardado(String nombre, boolean cambioPuntual, int dias, LocalDate desde, LocalDate hasta) {
}
