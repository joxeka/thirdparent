package es.thirdparent.correo.dto;

import java.time.LocalDateTime;
import java.util.List;

import es.thirdparent.correo.model.EstadoCorreo;

/**
 * Un correo del historial, con lo que se apuntó, los motivos o avisos y lo que se puede apuntar desde la revisión.
 */
public record CorreoVista(Long id, String asunto, LocalDateTime fecha, String enlace, EstadoCorreo estado,
        List<String> creado, List<String> motivos, List<SugerenciaVista> sugerencias, String remitente) {

    public CorreoVista(Long id, String asunto, LocalDateTime fecha, String enlace, EstadoCorreo estado,
            List<String> creado, List<String> motivos, List<SugerenciaVista> sugerencias) {
        this(id, asunto, fecha, enlace, estado, creado, motivos, sugerencias, null);
    }

    public CorreoVista(Long id, String asunto, LocalDateTime fecha, String enlace, EstadoCorreo estado,
            List<String> creado, List<String> motivos) {
        this(id, asunto, fecha, enlace, estado, creado, motivos, List.of());
    }

    public boolean porRevisar() {
        return estado == EstadoCorreo.POR_REVISAR;
    }

    /** Algo que la IA sacó del correo y falta apuntar; {@code posicion} la identifica dentro del correo. */
    public record SugerenciaVista(int posicion, boolean agenda, String titulo) {
    }
}
