package es.thirdparent.correo.service;

import java.util.List;

import tools.jackson.databind.node.ObjectNode;

/**
 * Servicio de IA que lee un correo y dice qué hay que apuntar. Hay uno por proveedor ({@link ClienteOpenAi} y
 * {@link ClienteAnthropic}); cuál se usa lo decide {@code IA_PROVEEDOR}.
 * <p>
 * Solo se envía lo que dice la spec: fecha, asunto, texto y adjuntos admitidos del correo, los nombres de los
 * hijos con sus pistas y las líneas de lo ya apuntado. Ni la petición ni la respuesta se registran en los logs.
 */
public interface ClienteIa {

    /**
     * Extrae lo que hay que apuntar. {@code adjuntos} son solo los que se envían; {@code apuntado}, una línea por
     * cosa ya apuntada, con su referencia al principio.
     *
     * @throws IaNoDisponibleException si el servicio falla o su respuesta no se puede usar; el correo se reintenta
     */
    Extraccion extraer(CorreoEntrante correo, List<Adjunto> adjuntos, List<String> hijos, List<String> apuntado);

    /**
     * Petición de texto con salida estructurada: devuelve el JSON que cumple {@code esquema}. La usa el asistente;
     * quien llama decide qué se envía y lee la respuesta.
     *
     * @throws IaNoDisponibleException si el servicio falla o no devuelve una respuesta completa
     */
    String responder(String instrucciones, String texto, ObjectNode esquema);
}
