package es.thirdparent.correo.service;

/** El servicio de IA no ha respondido o su respuesta no se puede usar. El correo se reintenta más tarde. */
public class IaNoDisponibleException extends RuntimeException {

    public IaNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public IaNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
