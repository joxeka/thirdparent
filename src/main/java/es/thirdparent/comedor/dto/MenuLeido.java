package es.thirdparent.comedor.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Un menú del comedor tal como se ha sacado de un correo, con las fechas ya comprobadas.
 *
 * @param nombre el que le da el cole, o {@code null}
 * @param cambioPuntual si solo cambia algunos días de un menú ya enviado
 */
public record MenuLeido(String nombre, boolean cambioPuntual, List<Dia> dias) {

    public MenuLeido {
        dias = dias == null ? List.of() : List.copyOf(dias);
    }

    /** Los platos de un día; cualquiera puede faltar. */
    public record Dia(LocalDate fecha, String primero, String segundo, String postre) {
    }
}
