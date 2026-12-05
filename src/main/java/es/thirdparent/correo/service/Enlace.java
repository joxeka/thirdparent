package es.thirdparent.correo.service;

/**
 * Un enlace de un correo a un archivo de un dominio permitido, como los «adjuntos» de Alexia, que llegan como
 * enlace y no como adjunto. {@link #toString()} no muestra la dirección, que lleva un token de acceso.
 *
 * @param nombre nombre del archivo, tal como lo muestra el correo
 * @param url dirección del archivo
 */
public record Enlace(String nombre, String url) {

    @Override
    public String toString() {
        return "Enlace[nombre=" + nombre + "]";
    }
}
