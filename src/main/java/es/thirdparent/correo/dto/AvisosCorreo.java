package es.thirdparent.correo.dto;

/** Avisos del correo para el panel: correos por revisar y conexión caída. */
public record AvisosCorreo(long porRevisar, boolean caida) {

    public static final AvisosCorreo NINGUNO = new AvisosCorreo(0, false);

    public boolean hayAlguno() {
        return porRevisar > 0 || caida;
    }
}
