package es.thirdparent.correo.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import es.thirdparent.correo.config.CorreoAjustes;

/**
 * Descarga los archivos enlazados de un correo para leerlos como adjuntos. Solo de los dominios permitidos y por
 * HTTPS, también tras una redirección, y como mucho del tamaño máximo de un adjunto. Lo que no es un archivo (una
 * página web) se descarta sin avisar.
 * <p>
 * Alexia no entrega el archivo en el enlace: devuelve una página ASP.NET que, al cargarse, hace un «postback»
 * ({@code __doPostBack("devolver_fichero")}) y es la respuesta a ese envío la que trae el PDF. Si la página es de
 * ese tipo, se repite el envío una vez, con las cookies de esa misma descarga. Todo se lee en memoria.
 */
@Component
public class DescargaEnlaces {

    private static final Logger log = LoggerFactory.getLogger(DescargaEnlaces.class);
    private static final int REDIRECCIONES = 3;
    private static final Duration ESPERA = Duration.ofSeconds(30);
    private static final Pattern NOMBRE_EN_CABECERA = Pattern.compile("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern EXTENSION = Pattern.compile("\\.([a-z0-9]{2,5})$", Pattern.CASE_INSENSITIVE);
    private static final List<String> PAGINAS = List.of("htm", "html", "aspx", "asp", "php", "jsp");
    private static final Pattern POSTBACK = Pattern.compile("__doPostBack\\(\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern FORMULARIO = Pattern.compile("<form\\b[^>]*\\baction\\s*=\\s*(['\"])(.*?)\\1",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern OCULTO = Pattern.compile("<input\\b[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern ATRIBUTO = Pattern.compile("\\b(type|name|value)\\s*=\\s*(['\"])(.*?)\\2",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    /** Una página de «postback» es pequeña; más grande, no se trata como tal. */
    private static final int PAGINA_MAXIMA = 256 * 1024;

    private final CorreoAjustes ajustes;
    private final boolean soloHttps;

    @Autowired
    public DescargaEnlaces(CorreoAjustes ajustes) {
        this(ajustes, true);
    }

    /** Las pruebas usan un servidor local sin cifrar. */
    DescargaEnlaces(CorreoAjustes ajustes, boolean soloHttps) {
        this.ajustes = ajustes;
        this.soloHttps = soloHttps;
    }

    /** Un cliente por descarga, para que las cookies de una no pasen a otra. */
    private static HttpClient cliente() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    /** Resultado: los archivos descargados y los nombres de los que no se han podido descargar. */
    public record Descargas(List<Adjunto> adjuntos, List<String> fallidos) {
    }

    public Descargas descargar(List<Enlace> enlaces) {
        List<Adjunto> adjuntos = new ArrayList<>();
        List<String> fallidos = new ArrayList<>();
        for (Enlace e : enlaces) {
            try {
                descargar(e).ifPresent(adjuntos::add);
            } catch (IOException | IllegalArgumentException ex) {
                log.info("No se ha podido descargar un archivo enlazado: {}", ex.getClass().getSimpleName());
                if (pareceArchivo(e.nombre())) {
                    fallidos.add(e.nombre());
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                fallidos.add(e.nombre());
            }
        }
        return new Descargas(adjuntos, fallidos);
    }

    private Optional<Adjunto> descargar(Enlace enlace) throws IOException, InterruptedException {
        HttpClient http = cliente();
        URI uri = URI.create(enlace.url());
        String envio = null;
        boolean reenviado = false;
        for (int i = 0; i <= REDIRECCIONES + 1; i++) {
            if (!EnlacesDeArchivos.permitido(uri.toString(), ajustes.dominiosEnlaces(), soloHttps)) {
                throw new IOException("Dirección no permitida");
            }
            HttpRequest.Builder peticion = HttpRequest.newBuilder(uri).timeout(ESPERA);
            if (envio == null) {
                peticion.GET();
            } else {
                peticion.header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(envio));
                envio = null;
            }
            HttpResponse<InputStream> r = http.send(peticion.build(), HttpResponse.BodyHandlers.ofInputStream());
            int estado = r.statusCode();
            if (estado >= 300 && estado < 400) {
                r.body().close();
                String destino = r.headers().firstValue("Location")
                        .orElseThrow(() -> new IOException("Redirección sin destino"));
                uri = uri.resolve(destino);
                continue;
            }
            if (estado != 200) {
                r.body().close();
                throw new IOException("Respuesta " + estado);
            }
            if (!reenviado && r.headers().firstValue("Content-Type").orElse("").startsWith("text/html")) {
                Optional<Postback> postback = postback(uri, leerTexto(r.body()));
                if (postback.isEmpty()) {
                    return Optional.empty(); // una página web, no un archivo
                }
                reenviado = true;
                uri = postback.get().destino();
                envio = postback.get().cuerpo();
                continue;
            }
            return leer(enlace, r);
        }
        throw new IOException("Demasiadas redirecciones");
    }

    private record Postback(URI destino, String cuerpo) {
    }

    /** Si la página es un «postback» de ASP.NET que se lanza al cargar, el envío que la completa. */
    static Optional<Postback> postback(URI pagina, String html) {
        Matcher objetivo = POSTBACK.matcher(html);
        Matcher formulario = FORMULARIO.matcher(html);
        if (!objetivo.find() || !formulario.find() || !html.contains("__VIEWSTATE")) {
            return Optional.empty();
        }
        Map<String, String> campos = new LinkedHashMap<>();
        Matcher input = OCULTO.matcher(html);
        while (input.find()) {
            Map<String, String> atributos = new LinkedHashMap<>();
            Matcher a = ATRIBUTO.matcher(input.group());
            while (a.find()) {
                atributos.put(a.group(1).toLowerCase(Locale.ROOT), desescapar(a.group(3)));
            }
            if ("hidden".equalsIgnoreCase(atributos.get("type")) && atributos.containsKey("name")) {
                campos.put(atributos.get("name"), atributos.getOrDefault("value", ""));
            }
        }
        campos.put("__EVENTTARGET", objetivo.group(1));
        campos.putIfAbsent("__EVENTARGUMENT", "");
        StringBuilder cuerpo = new StringBuilder();
        campos.forEach((k, v) -> cuerpo.append(cuerpo.isEmpty() ? "" : "&")
                .append(URLEncoder.encode(k, StandardCharsets.UTF_8)).append('=')
                .append(URLEncoder.encode(v, StandardCharsets.UTF_8)));
        URI destino = pagina.resolve(desescapar(formulario.group(2)).replace(" ", "%20"));
        return Optional.of(new Postback(destino, cuerpo.toString()));
    }

    private static String leerTexto(InputStream cuerpo) throws IOException {
        try (InputStream entrada = cuerpo) {
            byte[] datos = entrada.readNBytes(PAGINA_MAXIMA);
            return new String(datos, StandardCharsets.UTF_8);
        }
    }

    private static String desescapar(String texto) {
        return texto.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'");
    }

    private Optional<Adjunto> leer(Enlace enlace, HttpResponse<InputStream> r) throws IOException {
        long maximo = ajustes.tamanoMaximoAdjunto().toBytes();
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        long leidos = 0;
        try (InputStream entrada = r.body()) {
            byte[] trozo = new byte[8192];
            int n;
            while ((n = entrada.read(trozo)) != -1) {
                leidos += n;
                if (leidos <= maximo) {
                    salida.write(trozo, 0, n);
                } else {
                    break; // no hace falta saber cuánto más ocupa
                }
            }
        }
        byte[] datos = salida.toByteArray();
        String nombre = r.headers().firstValue("Content-Disposition").map(NOMBRE_EN_CABECERA::matcher)
                .filter(Matcher::find).map(m -> m.group(1)).filter(n -> enlace.nombre().equals("archivo enlazado"))
                .orElse(enlace.nombre());
        String tipo = tipo(r.headers().firstValue("Content-Type").orElse(""), datos, nombre);
        Adjunto adjunto = new Adjunto(nombre, tipo, leidos, leidos <= maximo ? datos : null);
        if (adjunto.esPdf() || adjunto.esImagen() || pareceArchivo(nombre) && !tipo.startsWith("text/html")) {
            return Optional.of(adjunto);
        }
        return Optional.empty(); // una página web, no un archivo
    }

    private static String tipo(String cabecera, byte[] datos, String nombre) {
        String tipo = cabecera.split(";")[0].strip().toLowerCase(Locale.ROOT);
        if (tipo.equals("application/pdf") || tipo.startsWith("image/")) {
            return tipo;
        }
        if (datos.length >= 4 && datos[0] == '%' && datos[1] == 'P' && datos[2] == 'D' && datos[3] == 'F') {
            return "application/pdf";
        }
        String n = nombre.toLowerCase(Locale.ROOT);
        if (n.endsWith(".pdf") && !tipo.startsWith("text/")) {
            return "application/pdf";
        }
        return tipo.isEmpty() ? "application/octet-stream" : tipo;
    }

    /** ¿El nombre tiene extensión de archivo (y no de página web)? */
    static boolean pareceArchivo(String nombre) {
        Matcher m = EXTENSION.matcher(nombre == null ? "" : nombre.strip());
        return m.find() && !PAGINAS.contains(m.group(1).toLowerCase(Locale.ROOT));
    }
}
