package es.thirdparent.cuentas.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una familia: la dueña de los datos de sus hijos. */
@Entity
@Table(name = "familia")
public class Familia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn;

    protected Familia() {
    }

    public Familia(Instant creadaEn) {
        this.creadaEn = creadaEn;
    }

    public Long getId() {
        return id;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }
}
