package es.thirdparent.correo.service;

/**
 * Un adjunto de un correo, en memoria. {@code datos} es {@code null} si supera el tamaño máximo y no se ha leído.
 */
public record Adjunto(String nombre, String tipo, long tamano, byte[] datos) {

    /** PDF o imagen que la IA sabe leer, ya leído. */
    public boolean seEnvia() {
        return datos != null && (esPdf() || esImagen());
    }

    public boolean esPdf() {
        return "application/pdf".equals(tipo);
    }

    public boolean esImagen() {
        return tipo != null && tipo.matches("image/(jpeg|png|gif|webp)");
    }

    @Override
    public String toString() {
        return "Adjunto[nombre=" + nombre + ", tipo=" + tipo + ", tamano=" + tamano + "]";
    }
}
