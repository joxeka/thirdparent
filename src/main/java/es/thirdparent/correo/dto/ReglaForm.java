package es.thirdparent.correo.dto;

import java.util.ArrayList;
import java.util.List;

/** De quién son los correos de un remitente: unos hijos o toda la familia. El remitente sale del correo elegido. */
public class ReglaForm {

    private boolean paraTodos;

    private List<Long> hijos = new ArrayList<>();

    public boolean isParaTodos() {
        return paraTodos;
    }

    public void setParaTodos(boolean paraTodos) {
        this.paraTodos = paraTodos;
    }

    public List<Long> getHijos() {
        return hijos;
    }

    public void setHijos(List<Long> hijos) {
        this.hijos = hijos == null ? new ArrayList<>() : hijos;
    }
}
