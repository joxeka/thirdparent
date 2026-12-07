package es.thirdparent.agenda.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.dto.Rayas;

/** Una aparición de una cosa de la agenda en un día concreto (una serie aparece una vez por cada día que toca). */
public record Ocurrencia(Long id, String titulo, TipoAgenda tipo, LocalDate fecha, LocalTime horaInicio,
        LocalTime horaFin, boolean importante, boolean repetida, List<HijoVista> hijos) {

    /** Por día; dentro del día, primero lo de todo el día y después por hora. */
    public static final Comparator<Ocurrencia> ORDEN = Comparator.comparing(Ocurrencia::fecha)
            .thenComparing(Ocurrencia::horaInicio, Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(Ocurrencia::titulo);

    public boolean deTodoElDia() {
        return horaInicio == null;
    }

    public boolean esDe(Long hijoId) {
        return hijos.isEmpty() || hijos.stream().anyMatch(h -> h.id().equals(hijoId));
    }

    /** El borde en rayas con los colores de todos, si es de varios hijos. */
    public String rayas() {
        return Rayas.de(hijos);
    }
}
