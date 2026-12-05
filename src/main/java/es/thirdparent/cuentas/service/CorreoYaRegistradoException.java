package es.thirdparent.cuentas.service;

/** El correo del registro ya pertenece a otra cuenta. */
public class CorreoYaRegistradoException extends RuntimeException {

    public CorreoYaRegistradoException() {
        super("El correo ya tiene cuenta");
    }
}
