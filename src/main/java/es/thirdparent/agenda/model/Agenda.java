package es.thirdparent.agenda.model;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import es.thirdparent.hijos.model.Hijo;

/**
 * Una cosa de la agenda. Si tiene días de la semana es una serie semanal: se guarda una vez y sus apariciones se
 * calculan al leer. Sin hijos, es de toda la familia.
 */
@Entity
@Table(name = "agenda")
public class Agenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "familia_id", nullable = false, updatable = false)
    private Long familiaId;

    @Column(nullable = false, length = 100)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoAgenda tipo;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "hora_inicio")
    private LocalTime horaInicio;

    @Column(name = "hora_fin")
    private LocalTime horaFin;

    @Column(length = 1000)
    private String notas;

    /** Máscara de lunes (bit 0) a domingo (bit 6); {@code null} si no se repite. */
    @Column(name = "dias_semana")
    private Short diasSemana;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Column(nullable = false)
    private boolean importante;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    /** Correo del que se creó, si vino de uno. Editar la cosa no lo cambia. */
    @Column(name = "correo_id", updatable = false)
    private Long correoId;

    @ManyToMany
    @JoinTable(name = "agenda_hijo", joinColumns = @JoinColumn(name = "agenda_id"),
            inverseJoinColumns = @JoinColumn(name = "hijo_id"))
    private Set<Hijo> hijos = new LinkedHashSet<>();

    protected Agenda() {
    }

    public Agenda(Long familiaId, Instant creadoEn) {
        this.familiaId = familiaId;
        this.creadoEn = creadoEn;
    }

    public void actualizar(String titulo, TipoAgenda tipo, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
            String notas, Set<DayOfWeek> dias, LocalDate fechaFin, Set<Hijo> hijos) {
        this.titulo = titulo;
        this.tipo = tipo;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.horaFin = horaInicio == null ? null : horaFin;
        this.notas = notas;
        this.diasSemana = dias == null || dias.isEmpty() ? null : mascara(dias);
        this.fechaFin = this.diasSemana == null ? null : fechaFin;
        this.hijos.clear();
        this.hijos.addAll(hijos);
    }

    public void alternarImportante() {
        importante = !importante;
    }

    /** Marca o desmarca como importante, desde el formulario. */
    public void marcarImportante(boolean importante) {
        this.importante = importante;
    }

    public boolean seRepite() {
        return diasSemana != null;
    }

    public Set<DayOfWeek> dias() {
        EnumSet<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);
        if (diasSemana != null) {
            for (DayOfWeek d : DayOfWeek.values()) {
                if ((diasSemana & (1 << (d.getValue() - 1))) != 0) {
                    dias.add(d);
                }
            }
        }
        return dias;
    }

    static short mascara(Set<DayOfWeek> dias) {
        int m = 0;
        for (DayOfWeek d : dias) {
            m |= 1 << (d.getValue() - 1);
        }
        return (short) m;
    }

    /** ¿Aparece en este día? */
    public boolean ocurreEl(LocalDate dia) {
        if (diasSemana == null) {
            return dia.equals(fecha);
        }
        return !dia.isBefore(fecha) && (fechaFin == null || !dia.isAfter(fechaFin)) && dias().contains(dia.getDayOfWeek());
    }

    /** Marca que se creó a partir de un correo; solo antes de guardarla por primera vez. */
    public void venirDeCorreo(Long correoId) {
        this.correoId = correoId;
    }

    public Long getCorreoId() {
        return correoId;
    }

    public Long getId() {
        return id;
    }

    public Long getFamiliaId() {
        return familiaId;
    }

    public String getTitulo() {
        return titulo;
    }

    public TipoAgenda getTipo() {
        return tipo;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public String getNotas() {
        return notas;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public boolean isImportante() {
        return importante;
    }

    public Set<Hijo> getHijos() {
        return hijos;
    }
}
