package es.thirdparent.correo.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * De dónde salen los correos. Hoy, Gmail por IMAP con contraseña de aplicación; más adelante, la API de Gmail con
 * OAuth. Ninguna implementación cambia nada en el buzón: solo lee.
 */
public interface FuenteCorreo {

    /**
     * Etiquetas del buzón, por nombre completo.
     *
     * @throws CredencialesRechazadasException si el proveedor no acepta los datos
     */
    List<String> etiquetas(Buzon buzon);

    /**
     * Correos de la etiqueta posteriores a la marca. Sin marca, o si la etiqueta ha cambiado de UIDVALIDITY, los
     * recibidos desde {@code desde}.
     *
     * @throws CredencialesRechazadasException si el proveedor no acepta los datos
     */
    Lote nuevos(Buzon buzon, String etiqueta, Marca marca, Instant desde);

    /** Un correo concreto de la etiqueta, por su Message-ID, para reintentarlo. */
    Optional<CorreoEntrante> uno(Buzon buzon, String etiqueta, String mensajeId);
}
