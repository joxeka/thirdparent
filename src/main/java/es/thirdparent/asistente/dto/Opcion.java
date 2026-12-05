package es.thirdparent.asistente.dto;

/** Una respuesta rápida: lo que pone el botón, el valor que envía y, si es un hijo, su color. */
public record Opcion(String etiqueta, String valor, String color) {

    public Opcion(String etiqueta, String valor) {
        this(etiqueta, valor, null);
    }
}
