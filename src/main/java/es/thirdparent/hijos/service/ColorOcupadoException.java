package es.thirdparent.hijos.service;

/** El color elegido ya lo tiene un hermano y quedan colores libres. */
public class ColorOcupadoException extends RuntimeException {

    public ColorOcupadoException() {
        super("Color ocupado por un hermano");
    }
}
