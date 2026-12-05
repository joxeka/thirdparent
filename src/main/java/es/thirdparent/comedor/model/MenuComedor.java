package es.thirdparent.comedor.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un menú del comedor de una familia, identificado por el nombre que le da el cole («General», «Sólido»). */
@Entity
@Table(name = "menu_comedor")
public class MenuComedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "familia_id", nullable = false, updatable = false)
    private Long familiaId;

    @Column(nullable = false, length = 60, updatable = false)
    private String nombre;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected MenuComedor() {
    }

    public MenuComedor(Long familiaId, String nombre, Instant creadoEn) {
        this.familiaId = familiaId;
        this.nombre = nombre;
        this.creadoEn = creadoEn;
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
}
