package es.thirdparent.asistente.dto;

import java.util.List;

import es.thirdparent.asistente.model.Pregunta;

/**
 * Lo que el asistente contesta en un turno: sus mensajes y, como mucho, una de estas cosas: una pregunta con sus
 * respuestas rápidas, la revisión de lo que va a apuntar o la confirmación de lo apuntado.
 *
 * @param formulario si ofrece abrir el formulario relleno con lo entendido
 */
public record Turno(List<String> mensajes, Pregunta pregunta, List<Opcion> opciones, List<CosaRevision> revision,
        String apuntado, String enlace, boolean formulario) {

    public Turno {
        mensajes = List.copyOf(mensajes);
        opciones = opciones == null ? List.of() : List.copyOf(opciones);
        revision = revision == null ? List.of() : List.copyOf(revision);
    }

    public static Turno decir(String... mensajes) {
        return new Turno(List.of(mensajes), null, null, null, null, null, false);
    }

    public static Turno conFormulario(String... mensajes) {
        return new Turno(List.of(mensajes), null, null, null, null, null, true);
    }

    public static Turno preguntar(List<String> mensajes, Pregunta pregunta, List<Opcion> opciones) {
        return new Turno(mensajes, pregunta, opciones, null, null, null, false);
    }

    public static Turno revisar(List<CosaRevision> revision) {
        return new Turno(List.of("Esto es lo que voy a apuntar. ¿Está bien?"), null, null, revision, null, null,
                false);
    }

    public static Turno hecho(String apuntado, String enlace) {
        return new Turno(List.of("¿Apunto algo más?"), null, null, null, apuntado, enlace, false);
    }

    public boolean enRevision() {
        return !revision.isEmpty();
    }
}
