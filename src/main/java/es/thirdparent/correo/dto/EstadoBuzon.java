package es.thirdparent.correo.dto;

import java.time.LocalDateTime;

/** Lo que la familia ve de su buzón conectado. Nunca lleva la contraseña. */
public record EstadoBuzon(String direccion, String etiqueta, boolean caida, LocalDateTime ultimaLectura) {

    public boolean sinEtiqueta() {
        return etiqueta == null;
    }
}
