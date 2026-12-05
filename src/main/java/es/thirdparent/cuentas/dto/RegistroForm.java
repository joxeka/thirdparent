package es.thirdparent.cuentas.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos del formulario de registro. El nombre y el correo llegan sin los espacios de los extremos, así que su
 * longitud se valida ya recortada; la contraseña se valida tal cual.
 */
public class RegistroForm {

    public static final int NOMBRE_MAX = 80;
    public static final int CORREO_MAX = 254;
    public static final int CONTRASENA_MIN = 10;
    public static final int CONTRASENA_MAX = 128;

    @NotBlank(message = "Escribe tu nombre.")
    @Size(max = NOMBRE_MAX, message = "El nombre puede tener hasta 80 caracteres.")
    private String nombre;

    @NotBlank(message = "Escribe tu correo.")
    @Email(message = "Ese correo no parece válido.")
    @Size(max = CORREO_MAX, message = "Ese correo es demasiado largo.")
    private String correo;

    @NotNull(message = "Elige una contraseña.")
    @Size(min = CONTRASENA_MIN, max = CONTRASENA_MAX,
            message = "La contraseña debe tener entre 10 y 128 caracteres.")
    private String contrasena;

    @AssertTrue(message = "Para crear la cuenta tienes que aceptar la política de privacidad.")
    private boolean aceptaPrivacidad;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.strip();
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.strip();
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public boolean isAceptaPrivacidad() {
        return aceptaPrivacidad;
    }

    public void setAceptaPrivacidad(boolean aceptaPrivacidad) {
        this.aceptaPrivacidad = aceptaPrivacidad;
    }
}
