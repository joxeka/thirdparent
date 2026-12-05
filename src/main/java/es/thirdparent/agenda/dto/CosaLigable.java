package es.thirdparent.agenda.dto;

import java.time.LocalDate;

/** Una cosa de la agenda a la que se puede ligar un pendiente. */
public record CosaLigable(Long id, String titulo, LocalDate fecha) {
}
