package es.thirdparent.asistente.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

import es.thirdparent.pendientes.model.TipoPendiente;

/** Lo que hay que preparar para la cita del borrador; se apunta ligado a ella y para los mismos hijos. */
public record Preparacion(String titulo, TipoPendiente tipo, LocalDate fechaLimite, List<String> material,
        String notas) implements Serializable {

    public Preparacion {
        material = material == null ? List.of() : List.copyOf(material);
    }
}
