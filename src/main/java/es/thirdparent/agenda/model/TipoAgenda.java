package es.thirdparent.agenda.model;

/** Tipos de cosas de la agenda. */
public enum TipoAgenda {
    MEDICO("Médico"),
    COLE("Cole"),
    EXTRAESCOLAR("Extraescolar"),
    CUMPLEANOS("Cumpleaños"),
    TRAMITE("Trámite o pago"),
    OTRO("Otro");

    private final String etiqueta;

    TipoAgenda(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
