package es.thirdparent.correo.model;

/** Cómo quedó un correo leído. */
public enum EstadoCorreo {
    /** La IA falló y se reintentará en la siguiente lectura. */
    PENDIENTE("Pendiente de leer"),
    CREADO("Apuntado"),
    SIN_NADA("Sin nada que apuntar"),
    POR_REVISAR("Por revisar"),
    YA_ESTABA("Ya estaba apuntado"),
    REVISADO("Revisado");

    private final String etiqueta;

    EstadoCorreo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
