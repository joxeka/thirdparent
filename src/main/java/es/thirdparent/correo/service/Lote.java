package es.thirdparent.correo.service;

import java.util.List;

/** Correos nuevos de una lectura y la marca hasta la que se ha llegado. */
public record Lote(List<CorreoEntrante> correos, Marca marca) {
}
