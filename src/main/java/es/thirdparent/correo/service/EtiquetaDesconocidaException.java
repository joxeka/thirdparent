package es.thirdparent.correo.service;

/** La etiqueta elegida no está en el buzón. */
public class EtiquetaDesconocidaException extends RuntimeException {

    public EtiquetaDesconocidaException() {
        super("La etiqueta no existe en el buzón");
    }
}
