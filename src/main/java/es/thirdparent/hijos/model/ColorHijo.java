package es.thirdparent.hijos.model;

/** Paleta fija de colores para distinguir a los hijos. El nombre en minúsculas es el que usa la hoja de estilos. */
public enum ColorHijo {
    CORAL("Coral"),
    NARANJA("Naranja"),
    PERA("Pera"),
    MENTA("Menta"),
    AZUL("Azul"),
    LILA("Lila");

    private final String etiqueta;

    ColorHijo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getCss() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
