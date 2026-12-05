package es.thirdparent.hijos.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

import es.thirdparent.hijos.model.ColorHijo;

/** Formulario de alta y edición de un hijo. El nombre llega sin los espacios de los extremos. */
public class HijoForm {

    @NotBlank(message = "Escribe su nombre.")
    @Size(max = 40, message = "El nombre puede tener hasta 40 caracteres.")
    private String nombre;

    @NotNull(message = "Indica su fecha de nacimiento.")
    @PastOrPresent(message = "La fecha de nacimiento no puede ser posterior a hoy.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaNacimiento;

    @NotNull(message = "Elige un color.")
    private ColorHijo color;

    @Size(max = 60, message = "El curso puede tener hasta 60 caracteres.")
    private String curso;

    @Size(max = 100, message = "El tutor puede tener hasta 100 caracteres.")
    private String tutor;

    @Size(max = 200, message = "Las actividades pueden tener hasta 200 caracteres.")
    private String actividades;

    @Size(max = 200, message = "La pista puede tener hasta 200 caracteres.")
    private String otraPista;

    /** Menú del comedor: {@code auto}, {@code no} o el id de un menú de la familia. */
    private String comedor = "auto";

    public String getComedor() {
        return comedor;
    }

    public void setComedor(String comedor) {
        this.comedor = comedor == null || comedor.isBlank() ? "auto" : comedor.strip();
    }

    /** Sin espacios en los extremos; vacío se guarda como nada. */
    private static String limpio(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    public String getCurso() {
        return curso;
    }

    public void setCurso(String curso) {
        this.curso = limpio(curso);
    }

    public String getTutor() {
        return tutor;
    }

    public void setTutor(String tutor) {
        this.tutor = limpio(tutor);
    }

    public String getActividades() {
        return actividades;
    }

    public void setActividades(String actividades) {
        this.actividades = limpio(actividades);
    }

    public String getOtraPista() {
        return otraPista;
    }

    public void setOtraPista(String otraPista) {
        this.otraPista = limpio(otraPista);
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.strip();
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public ColorHijo getColor() {
        return color;
    }

    public void setColor(ColorHijo color) {
        this.color = color;
    }
}
