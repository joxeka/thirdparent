package es.thirdparent.agenda.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.Errors;

import es.thirdparent.agenda.model.TipoAgenda;

/** Formulario de una cosa de la agenda. Sin hijos elegidos, es de toda la familia. */
public class AgendaForm {

    @NotBlank(message = "Escribe qué es.")
    @Size(max = 100, message = "El título puede tener hasta 100 caracteres.")
    private String titulo;

    @NotNull(message = "Elige un tipo.")
    private TipoAgenda tipo;

    @NotNull(message = "Indica la fecha.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaFin;

    @Size(max = 1000, message = "Las notas pueden tener hasta 1000 caracteres.")
    private String notas;

    private List<Long> hijos = new ArrayList<>();

    private boolean repite;

    private boolean importante;

    private List<DayOfWeek> dias = new ArrayList<>();

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaFin;

    /** Reglas que cruzan campos; se añaden a los errores de Jakarta Validation. */
    public void validarCruzado(Errors errores) {
        if (horaFin != null && (horaInicio == null || !horaFin.isAfter(horaInicio))) {
            errores.rejectValue("horaFin", "orden", "La hora de fin tiene que ser posterior a la de inicio.");
        }
        if (repite && (dias == null || dias.isEmpty())) {
            errores.rejectValue("dias", "vacio", "Elige al menos un día de la semana.");
        }
        if (repite && fechaFin != null && fecha != null && fechaFin.isBefore(fecha)) {
            errores.rejectValue("fechaFin", "orden", "La fecha de fin no puede ser anterior a la de inicio.");
        }
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo == null ? null : titulo.strip();
    }

    public TipoAgenda getTipo() {
        return tipo;
    }

    public void setTipo(TipoAgenda tipo) {
        this.tipo = tipo;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public String getNotas() {
        return notas;
    }

    public void setNotas(String notas) {
        this.notas = notas == null || notas.isBlank() ? null : notas.strip();
    }

    public boolean isImportante() {
        return importante;
    }

    public void setImportante(boolean importante) {
        this.importante = importante;
    }

    public List<Long> getHijos() {
        return hijos;
    }

    public void setHijos(List<Long> hijos) {
        this.hijos = hijos == null ? new ArrayList<>() : hijos;
    }

    public boolean isRepite() {
        return repite;
    }

    public void setRepite(boolean repite) {
        this.repite = repite;
    }

    public List<DayOfWeek> getDias() {
        return dias;
    }

    public void setDias(List<DayOfWeek> dias) {
        this.dias = dias == null ? new ArrayList<>() : dias;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }
}
