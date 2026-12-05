package es.thirdparent.correo.model;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

/**
 * Regla de una familia: los correos de un remitente son de unos hijos concretos o de toda la familia. Si se dan de
 * baja todos sus hijos, la base de datos los quita de la regla y deja de aplicarse.
 */
@Entity
@Table(name = "regla_remitente")
public class ReglaRemitente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "familia_id", nullable = false, updatable = false)
    private Long familiaId;

    @Column(nullable = false, length = 320, updatable = false)
    private String remitente;

    @Column(name = "para_todos", nullable = false)
    private boolean paraTodos;

    @ElementCollection
    @CollectionTable(name = "regla_remitente_hijo", joinColumns = @JoinColumn(name = "regla_id"))
    @Column(name = "hijo_id", nullable = false)
    private Set<Long> hijos = new HashSet<>();

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected ReglaRemitente() {
    }

    public ReglaRemitente(Long familiaId, String remitente, Instant creadoEn) {
        this.familiaId = familiaId;
        this.remitente = remitente;
        this.creadoEn = creadoEn;
    }

    /** De toda la familia, o de los hijos dados si {@code paraTodos} es falso. */
    public void cambiar(boolean paraTodos, Set<Long> hijos) {
        this.paraTodos = paraTodos;
        this.hijos.clear();
        if (!paraTodos) {
            this.hijos.addAll(hijos);
        }
    }

    /** Se aplica si es de toda la familia o le queda algún hijo. */
    public boolean seAplica() {
        return paraTodos || !hijos.isEmpty();
    }

    public Long getId() {
        return id;
    }

    public Long getFamiliaId() {
        return familiaId;
    }

    public String getRemitente() {
        return remitente;
    }

    public boolean isParaTodos() {
        return paraTodos;
    }

    public Set<Long> getHijos() {
        return Set.copyOf(hijos);
    }
}
