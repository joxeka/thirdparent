package es.thirdparent.correo.service;

/** El proveedor de correo no acepta la dirección o la contraseña de aplicación. */
public class CredencialesRechazadasException extends RuntimeException {

    public CredencialesRechazadasException() {
        super("El proveedor de correo ha rechazado los datos de acceso");
    }
}
