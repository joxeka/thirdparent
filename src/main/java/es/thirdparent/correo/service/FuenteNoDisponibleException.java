package es.thirdparent.correo.service;

/** No se ha podido hablar con el proveedor de correo (red, servidor caído, etiqueta que ya no existe…). */
public class FuenteNoDisponibleException extends RuntimeException {

    public FuenteNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
