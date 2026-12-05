package es.thirdparent.correo.service;

/**
 * Datos de acceso a un buzón, con la contraseña ya descifrada. Solo vive en memoria mientras se lee;
 * {@link #toString()} no muestra la contraseña.
 */
public record Buzon(String direccion, String contrasena) {

    @Override
    public String toString() {
        return "Buzon[direccion=" + direccion + "]";
    }
}
