package es.thirdparent.comedor.dto;

/** Una opción del comedor en la ficha de un hijo: {@code auto}, {@code no} o el id de un menú. */
public record OpcionComedor(String valor, String etiqueta) {

    public static final String AUTO = "auto";
    public static final String NO = "no";
}
