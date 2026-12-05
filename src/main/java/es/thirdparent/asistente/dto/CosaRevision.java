package es.thirdparent.asistente.dto;

import java.util.List;

import es.thirdparent.hijos.dto.HijoVista;

/**
 * Una cosa tal como se enseña en la revisión antes de apuntarla.
 *
 * @param dia el día de la cita o «antes del…» de lo que hay que preparar
 * @param hora la hora de la cita, «Todo el día», o {@code null} si no es de la agenda
 */
public record CosaRevision(boolean agenda, String titulo, String tipo, String dia, String hora,
        List<HijoVista> para) {

    /** Color del hijo si es de uno solo; si no, {@code null} (de varios o de la familia). */
    public String color() {
        return para.size() == 1 ? para.get(0).color() : null;
    }
}
