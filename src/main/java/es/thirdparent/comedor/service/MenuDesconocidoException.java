package es.thirdparent.comedor.service;

/** La opción del comedor elegida no es de esta familia. */
public class MenuDesconocidoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MenuDesconocidoException() {
        super("Ese menú no es de la familia");
    }
}
