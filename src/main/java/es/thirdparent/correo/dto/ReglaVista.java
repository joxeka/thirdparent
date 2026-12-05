package es.thirdparent.correo.dto;

import java.util.List;

import es.thirdparent.hijos.dto.HijoVista;

/** Una regla por remitente, para enseñarla: de toda la familia o de esos hijos. */
public record ReglaVista(Long id, String remitente, boolean paraTodos, List<HijoVista> hijos) {
}
