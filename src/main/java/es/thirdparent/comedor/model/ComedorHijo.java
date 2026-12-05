package es.thirdparent.comedor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Lo que la familia ha elegido del comedor para un hijo. Sin fila, come en el cole el menú que mande el cole. Se
 * borra con el hijo.
 */
@Entity
@Table(name = "comedor_hijo")
public class ComedorHijo {

    @Id
    @Column(name = "hijo_id")
    private Long hijoId;

    /** {@code null}: el que mande el cole. */
    @Column(name = "menu_id")
    private Long menuId;

    @Column(name = "come_en_cole", nullable = false)
    private boolean comeEnCole;

    protected ComedorHijo() {
    }

    public ComedorHijo(Long hijoId) {
        this.hijoId = hijoId;
        this.comeEnCole = true;
    }

    public void elegir(boolean comeEnCole, Long menuId) {
        this.comeEnCole = comeEnCole;
        this.menuId = comeEnCole ? menuId : null;
    }

    public Long getHijoId() {
        return hijoId;
    }

    public Long getMenuId() {
        return menuId;
    }

    public boolean isComeEnCole() {
        return comeEnCole;
    }
}
