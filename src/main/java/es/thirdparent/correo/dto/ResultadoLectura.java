package es.thirdparent.correo.dto;

/** Cómo fue una lectura del buzón. */
public record ResultadoLectura(Tipo tipo, int nuevos) {

    public enum Tipo {
        HECHA,
        EN_CURSO,
        SIN_CONEXION,
        CAIDA,
        ERROR
    }

    public static ResultadoLectura de(Tipo tipo) {
        return new ResultadoLectura(tipo, 0);
    }
}
