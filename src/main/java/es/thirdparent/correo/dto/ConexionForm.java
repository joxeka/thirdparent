package es.thirdparent.correo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Formulario para conectar el buzón. La contraseña nunca se devuelve a la vista; {@link #toString()} no la muestra. */
public class ConexionForm {

    @NotBlank(message = "Escribe tu dirección de Gmail.")
    @Email(message = "Esa dirección no parece válida.")
    @Size(max = 254, message = "La dirección es demasiado larga.")
    private String direccion;

    @NotBlank(message = "Pega la contraseña de aplicación que te ha dado Google.")
    @Size(max = 64, message = "La contraseña de aplicación tiene 16 letras.")
    private String contrasena;

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion == null ? null : direccion.strip();
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    /** Se vacía antes de volver a pintar el formulario. */
    public void olvidarContrasena() {
        this.contrasena = null;
    }

    @Override
    public String toString() {
        return "ConexionForm[direccion=" + direccion + "]";
    }
}
