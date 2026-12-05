package es.thirdparent.hijos.dto;

import es.thirdparent.hijos.model.Hijo;

/** Lo que se enseña de un hijo junto a cada cosa: nombre y color. */
public record HijoVista(Long id, String nombre, String color) {

    public static HijoVista de(Hijo hijo) {
        return new HijoVista(hijo.getId(), hijo.getNombre(), hijo.getColor().getCss());
    }
}
