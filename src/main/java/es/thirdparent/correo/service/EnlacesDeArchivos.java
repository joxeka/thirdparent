package es.thirdparent.correo.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Busca en el cuerpo de un correo los enlaces a archivos de los dominios permitidos. Algunas plataformas de los
 * colegios, como Alexia, mandan la circular como enlace y no como adjunto.
 */
public final class EnlacesDeArchivos {

    /** Como mucho se descargan estos enlaces de un correo. */
    static final int MAXIMO = 5;

    private static final Pattern ANCLA = Pattern.compile(
            "<a\\b([^>]*?)href\\s*=\\s*(['\"])(.*?)\\2([^>]*)>(.*?)</a>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern TITULO = Pattern.compile("title\\s*=\\s*(['\"])(.*?)\\1",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern URL = Pattern.compile("https?://[^\\s<>\"')\\]]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern ETIQUETA = Pattern.compile("<[^>]*>");

    private EnlacesDeArchivos() {
    }

    /** Enlaces del HTML y del texto plano cuyo servidor es uno de {@code dominios} o un subdominio suyo. */
    public static List<Enlace> buscar(String html, String plano, List<String> dominios) {
        Map<String, Enlace> encontrados = new LinkedHashMap<>();
        if (html != null) {
            Matcher m = ANCLA.matcher(html);
            while (m.find()) {
                String url = desescapar(m.group(3).strip());
                Matcher t = TITULO.matcher(m.group(1) + " " + m.group(4));
                String nombre = t.find() ? t.group(2) : ETIQUETA.matcher(m.group(5)).replaceAll(" ");
                anadir(encontrados, url, desescapar(nombre).replaceAll("\\s+", " ").strip(), dominios);
            }
        }
        if (plano != null) {
            Matcher m = URL.matcher(plano);
            while (m.find()) {
                anadir(encontrados, m.group(), null, dominios);
            }
        }
        return new ArrayList<>(encontrados.values()).subList(0, Math.min(MAXIMO, encontrados.size()));
    }

    private static void anadir(Map<String, Enlace> encontrados, String url, String nombre, List<String> dominios) {
        if (encontrados.containsKey(url) || !permitido(url, dominios, true)) {
            return;
        }
        encontrados.put(url, new Enlace(nombre == null || nombre.isBlank() ? "archivo enlazado" : nombre, url));
    }

    /** ¿Es una dirección de uno de los dominios permitidos? Con {@code soloHttps}, además, cifrada. */
    static boolean permitido(String url, List<String> dominios, boolean soloHttps) {
        try {
            URI uri = new URI(url);
            String esquema = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!esquema.equals("https") && (soloHttps || !esquema.equals("http"))) {
                return false;
            }
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            return !host.isEmpty() && dominios.stream().map(d -> d.strip().toLowerCase(Locale.ROOT))
                    .filter(d -> !d.isEmpty()).anyMatch(d -> host.equals(d) || host.endsWith("." + d));
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static String desescapar(String texto) {
        return texto.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&nbsp;", " ");
    }
}
