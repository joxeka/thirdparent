package es.thirdparent.pendientes.model;

/** Tipos de pendientes. */
public enum TipoPendiente {
    TRABAJO("Trabajo para entregar"),
    MATERIAL("Material que comprar"),
    DISFRAZ("Disfraz"),
    PAGO("Pago"),
    TRAMITE("Trámite"),
    OTRO("Otro");

    private final String etiqueta;

    TipoPendiente(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
