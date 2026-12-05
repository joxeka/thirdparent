package es.thirdparent.correo.config;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * Ajustes del correo del cole, leídos de {@code thirdparent.correo} en application.yml. Las dos claves vienen de
 * variables de entorno ({@code IA_API_KEY} y {@code CORREO_CLAVE_CIFRADO}); sin cualquiera de ellas la función está
 * desactivada. {@link #toString()} no muestra las claves.
 *
 * @param proveedor servicio de IA ({@code IA_PROVEEDOR}): OpenAI o Anthropic
 * @param claveIa clave del servicio de IA
 * @param claveCifrado clave con la que se cifran las contraseñas de aplicación
 * @param modelo modelo de IA; vacío, el del proveedor
 * @param urlIa dirección base de la API de IA; vacía, la del proveedor
 * @param intervalo cada cuánto se leen los buzones
 * @param primeraLectura cuánto se lee hacia atrás al conectar o cambiar de etiqueta
 * @param tamanoMaximoAdjunto tamaño máximo de un adjunto que se envía a la IA
 * @param intentosIa lecturas que se reintenta un correo si la IA falla, antes de dejarlo por revisar
 * @param imap servidor IMAP
 * @param dominiosEnlaces dominios de los que se descargan los archivos enlazados en los correos (p. ej. Alexia)
 */
@ConfigurationProperties("thirdparent.correo")
public record CorreoAjustes(ProveedorIa proveedor, String claveIa, String claveCifrado, String modelo, String urlIa, Duration intervalo,
        PrimeraLectura primeraLectura, DataSize tamanoMaximoAdjunto, int intentosIa, Imap imap,
        List<String> dominiosEnlaces) {

    public CorreoAjustes {
        dominiosEnlaces = dominiosEnlaces == null ? List.of() : List.copyOf(dominiosEnlaces);
    }

    /**
     * Lo que se lee al conectar: los correos de los últimos {@code dias}, como mucho los {@code maximo} más recientes.
     * Los buzones VIP ({@code CORREO_BUZONES_VIP}) leen más.
     */
    public record PrimeraLectura(int dias, int maximo, int diasVip, int maximoVip, List<String> buzonesVip) {

        public PrimeraLectura {
            buzonesVip = buzonesVip == null ? List.of() : List.copyOf(buzonesVip);
        }

        public boolean esVip(String direccion) {
            return direccion != null && buzonesVip.stream()
                    .anyMatch(b -> b.strip().equalsIgnoreCase(direccion.strip().toLowerCase(Locale.ROOT)));
        }

        public int diasDe(String direccion) {
            return esVip(direccion) ? diasVip : dias;
        }

        public int maximoDe(String direccion) {
            return esVip(direccion) ? maximoVip : maximo;
        }
    }

    /** Servidor IMAP. En producción, Gmail con SSL; las pruebas usan uno en memoria. */
    public record Imap(String host, int puerto, boolean ssl, Duration tiempoMaximo) {
    }

    /** Modelo que se usa: el configurado o, si no hay, el del proveedor. */
    public String modeloIa() {
        return modelo == null || modelo.isBlank() ? proveedorIa().modeloPorDefecto() : modelo;
    }

    /** Dirección base de la API: la configurada o, si no hay, la del proveedor. */
    public String urlBaseIa() {
        return urlIa == null || urlIa.isBlank() ? proveedorIa().urlPorDefecto() : urlIa;
    }

    /** Proveedor configurado; OpenAI si no se dice. */
    public ProveedorIa proveedorIa() {
        return proveedor == null ? ProveedorIa.OPENAI : proveedor;
    }

    /** ¿Hay clave del servicio de IA? Basta para el asistente, que no lee buzones. */
    public boolean iaConfigurada() {
        return claveIa != null && !claveIa.isBlank();
    }

    /** ¿Está configurada la función? */
    public boolean activo() {
        return claveIa != null && !claveIa.isBlank() && claveCifrado != null && !claveCifrado.isBlank();
    }

    @Override
    public String toString() {
        return "CorreoAjustes[activo=" + activo() + ", proveedor=" + proveedorIa() + ", modelo=" + modeloIa() + ", intervalo=" + intervalo
                + ", primeraLectura=" + primeraLectura + ", tamanoMaximoAdjunto=" + tamanoMaximoAdjunto
                + ", intentosIa=" + intentosIa + ", imap=" + imap + ", dominiosEnlaces=" + dominiosEnlaces + "]";
    }
}
