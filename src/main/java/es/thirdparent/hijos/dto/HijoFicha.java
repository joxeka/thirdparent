package es.thirdparent.hijos.dto;

import java.time.LocalDate;

import es.thirdparent.hijos.model.ColorHijo;

/** Un hijo en la lista de la familia, con su edad ya calculada. */
public record HijoFicha(Long id, String nombre, LocalDate fechaNacimiento, ColorHijo color, String edad) {

    public String inicial() {
        return nombre.isEmpty() ? "" : nombre.substring(0, nombre.offsetByCodePoints(0, 1)).toUpperCase();
    }
}
