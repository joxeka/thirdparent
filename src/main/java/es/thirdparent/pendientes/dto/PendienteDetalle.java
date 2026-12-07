package es.thirdparent.pendientes.dto;

/** Un pendiente para su ventana de detalle: lo de la lista y, además, sus notas. */
public record PendienteDetalle(PendienteVista vista, String notas) {

    public boolean tieneNotas() {
        return notas != null && !notas.isBlank();
    }
}
