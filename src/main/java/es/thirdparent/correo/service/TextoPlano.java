package es.thirdparent.correo.service;

import java.util.regex.Pattern;

import org.springframework.web.util.HtmlUtils;

/** Convierte el HTML de un correo en texto legible para la IA. No pretende ser perfecto: basta con el contenido. */
final class TextoPlano {

    private static final Pattern BLOQUES_OCULTOS = Pattern.compile("(?is)<(style|script|head)[^>]*>.*?</\\1>");
    private static final Pattern COMENTARIOS = Pattern.compile("(?s)<!--.*?-->");
    private static final Pattern SALTOS = Pattern.compile("(?i)<br\\s*/?>|</(p|div|li|tr|h[1-6]|table|ul|ol)>");
    private static final Pattern CELDAS = Pattern.compile("(?i)</t[dh]>");
    private static final Pattern ETIQUETAS = Pattern.compile("<[^>]+>");
    private static final Pattern ESPACIOS = Pattern.compile("[ \\t\\x0B\\f\\r\\u00A0]+");
    private static final Pattern LINEAS_VACIAS = Pattern.compile("\\n\\s*\\n(\\s*\\n)+");

    private TextoPlano() {
    }

    static String deHtml(String html) {
        String t = BLOQUES_OCULTOS.matcher(html).replaceAll(" ");
        t = COMENTARIOS.matcher(t).replaceAll(" ");
        t = SALTOS.matcher(t).replaceAll("\n");
        t = CELDAS.matcher(t).replaceAll(" \t ");
        t = ETIQUETAS.matcher(t).replaceAll("");
        t = HtmlUtils.htmlUnescape(t);
        t = ESPACIOS.matcher(t).replaceAll(" ");
        t = LINEAS_VACIAS.matcher(t).replaceAll("\n\n");
        return t.lines().map(String::strip).reduce((a, b) -> a + "\n" + b).orElse("").strip();
    }
}
