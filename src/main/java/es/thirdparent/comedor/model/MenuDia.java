package es.thirdparent.comedor.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Lo que trae un menú un día. Hay uno por menú y fecha: leerlo otra vez lo sustituye. */
@Entity
@Table(name = "menu_dia")
public class MenuDia {

    public static final int PLATO_MAX = 150;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "menu_id", nullable = false, updatable = false)
    private Long menuId;

    @Column(nullable = false, updatable = false)
    private LocalDate fecha;

    @Column(length = PLATO_MAX)
    private String primero;

    @Column(length = PLATO_MAX)
    private String segundo;

    @Column(length = PLATO_MAX)
    private String postre;

    @Column(name = "correo_id")
    private Long correoId;

    protected MenuDia() {
    }

    public MenuDia(Long menuId, LocalDate fecha) {
        this.menuId = menuId;
        this.fecha = fecha;
    }

    public void cambiar(String primero, String segundo, String postre, Long correoId) {
        this.primero = primero;
        this.segundo = segundo;
        this.postre = postre;
        this.correoId = correoId;
    }

    public Long getId() {
        return id;
    }

    public Long getMenuId() {
        return menuId;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public String getPrimero() {
        return primero;
    }

    public String getSegundo() {
        return segundo;
    }

    public String getPostre() {
        return postre;
    }
}
