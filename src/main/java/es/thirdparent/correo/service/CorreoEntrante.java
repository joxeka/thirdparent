package es.thirdparent.correo.service;

import java.time.Instant;
import java.util.List;

/**
 * Un correo ya normalizado, venga de la fuente que venga. Su contenido no se guarda ni se registra en los logs;
 * {@link #toString()} solo muestra el identificador.
 *
 * @param uid posición del correo en la etiqueta, para saber por dónde se va
 * @param mensajeId identificador único del correo (Message-ID)
 * @param texto cuerpo en texto plano, con el HTML ya convertido
 * @param enlace dirección para abrirlo en Gmail
 * @param enlaces archivos enlazados desde dominios permitidos, que se descargan como si fueran adjuntos
 * @param remitente dirección de quien lo envía, en minúsculas, o {@code null} si no se sabe
 */
public record CorreoEntrante(long uid, String mensajeId, Instant fecha, String asunto, String texto,
        List<Adjunto> adjuntos, String enlace, List<Enlace> enlaces, String remitente) {

    /** Sin remitente conocido. */
    public CorreoEntrante(long uid, String mensajeId, Instant fecha, String asunto, String texto,
            List<Adjunto> adjuntos, String enlace, List<Enlace> enlaces) {
        this(uid, mensajeId, fecha, asunto, texto, adjuntos, enlace, enlaces, null);
    }

    /** Sin archivos enlazados. */
    public CorreoEntrante(long uid, String mensajeId, Instant fecha, String asunto, String texto,
            List<Adjunto> adjuntos, String enlace) {
        this(uid, mensajeId, fecha, asunto, texto, adjuntos, enlace, List.of());
    }

    @Override
    public String toString() {
        return "CorreoEntrante[uid=" + uid + ", mensajeId=" + mensajeId + "]";
    }
}
