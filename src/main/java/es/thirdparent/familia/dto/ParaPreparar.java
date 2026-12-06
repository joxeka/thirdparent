package es.thirdparent.familia.dto;

import java.util.List;

import es.thirdparent.pendientes.dto.PendienteVista;

/**
 * Lo que hay que preparar, arriba del inicio.
 *
 * @param sinHacer todos los pendientes sin hacer, primero lo que vence antes y, el mismo día, lo importante
 * @param hechos lo preparado hace poco, para poder deshacerlo
 */
public record ParaPreparar(List<PendienteVista> sinHacer, List<PendienteVista> hechos) {
}
