package es.thirdparent.hijos.model;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un hijo de una familia: nombre, fecha de nacimiento, color y, si se quiere, pistas para reconocer sus correos. */
@Entity
@Table(name = "hijo")
public class Hijo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "familia_id", nullable = false, updatable = false)
    private Long familiaId;

    @Column(nullable = false, length = 40)
    private String nombre;

    @Column(name = "fecha_nacimiento", nullable = false)
    private LocalDate fechaNacimiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ColorHijo color;

    @Column(length = 60)
    private String curso;

    @Column(length = 100)
    private String tutor;

    @Column(length = 200)
    private String actividades;

    @Column(name = "otra_pista", length = 200)
    private String otraPista;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected Hijo() {
    }

    public Hijo(Long familiaId, String nombre, LocalDate fechaNacimiento, ColorHijo color, Instant creadoEn) {
        this.familiaId = familiaId;
        this.nombre = nombre;
        this.fechaNacimiento = fechaNacimiento;
        this.color = color;
        this.creadoEn = creadoEn;
    }

    public void actualizar(String nombre, LocalDate fechaNacimiento, ColorHijo color) {
        this.nombre = nombre;
        this.fechaNacimiento = fechaNacimiento;
        this.color = color;
    }

    public void cambiarPistas(String curso, String tutor, String actividades, String otraPista) {
        this.curso = curso;
        this.tutor = tutor;
        this.actividades = actividades;
        this.otraPista = otraPista;
    }

    public String getCurso() {
        return curso;
    }

    public String getTutor() {
        return tutor;
    }

    public String getActividades() {
        return actividades;
    }

    public String getOtraPista() {
        return otraPista;
    }

    public Long getId() {
        return id;
    }

    public Long getFamiliaId() {
        return familiaId;
    }

    public String getNombre() {
        return nombre;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public ColorHijo getColor() {
        return color;
    }
}
