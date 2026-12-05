package es.thirdparent.pendientes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Un elemento de la lista de material de un pendiente. */
@Embeddable
public class Material {

    @Column(nullable = false, length = 80)
    private String texto;

    @Column(nullable = false)
    private boolean comprado;

    protected Material() {
    }

    public Material(String texto, boolean comprado) {
        this.texto = texto;
        this.comprado = comprado;
    }

    public String getTexto() {
        return texto;
    }

    public boolean isComprado() {
        return comprado;
    }

    void alternar() {
        comprado = !comprado;
    }
}
