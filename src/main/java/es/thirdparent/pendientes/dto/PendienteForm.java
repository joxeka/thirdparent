package es.thirdparent.pendientes.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.Errors;

import es.thirdparent.pendientes.model.TipoPendiente;

/** Formulario de un pendiente. El material se escribe un elemento por línea. */
public class PendienteForm {

    public static final int MATERIAL_MAX = 80;

    @NotBlank(message = "Escribe qué hay que hacer.")
    @Size(max = 100, message = "El título puede tener hasta 100 caracteres.")
    private String titulo;

    @NotNull(message = "Elige un tipo.")
    private TipoPendiente tipo;

    @NotNull(message = "Indica la fecha límite.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaLimite;

    @Size(max = 1000, message = "Las notas pueden tener hasta 1000 caracteres.")
    private String notas;

    private List<Long> hijos = new ArrayList<>();

    private Long agendaId;

    private String material;

    private boolean importante;

    /** Elementos del material, sin líneas vacías. */
    public List<String> elementosDeMaterial() {
        if (material == null) {
            return List.of();
        }
        return material.lines().map(String::strip).filter(l -> !l.isEmpty()).toList();
    }

    public void validarCruzado(Errors errores) {
        if (elementosDeMaterial().stream().anyMatch(l -> l.length() > MATERIAL_MAX)) {
            errores.rejectValue("material", "largo", "Cada elemento del material puede tener hasta 80 caracteres.");
        }
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo == null ? null : titulo.strip();
    }

    public TipoPendiente getTipo() {
        return tipo;
    }

    public void setTipo(TipoPendiente tipo) {
        this.tipo = tipo;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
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

    public Long getAgendaId() {
        return agendaId;
    }

    public void setAgendaId(Long agendaId) {
        this.agendaId = agendaId;
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material;
    }
}
