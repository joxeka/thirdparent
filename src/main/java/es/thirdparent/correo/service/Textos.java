package es.thirdparent.correo.service;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Comparaciones de texto tolerantes: sin mayúsculas, tildes ni signos. */
final class Textos {

    private static final Set<String> VACIAS = Set.of("a", "al", "de", "del", "el", "la", "los", "las", "en", "y",
            "e", "o", "u", "un", "una", "unos", "unas", "para", "por", "con", "sin", "su", "sus", "que");

    private Textos() {
    }

    /** Minúsculas, sin tildes y con los signos convertidos en espacios. */
    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
    }

    /** ¿Es el mismo hijo? Coincide el nombre completo o su primera palabra. */
    static boolean mismoNombre(String nombreHijo, String nombreDado) {
        String a = normalizar(nombreHijo);
        String b = normalizar(nombreDado);
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        return a.equals(b) || a.split(" ")[0].equals(b.split(" ")[0]);
    }

    /**
     * ¿Dos títulos hablan de lo mismo? Sin palabras vacías, coinciden o uno contiene al otro. Heurística simple a
     * propósito (design D6).
     */
    static boolean parecidos(String uno, String otro) {
        String a = significativas(uno);
        String b = significativas(otro);
        return !a.isEmpty() && !b.isEmpty() && (a.equals(b) || a.contains(b) || b.contains(a));
    }

    private static String significativas(String titulo) {
        return Arrays.stream(normalizar(titulo).split(" "))
                .filter(p -> !p.isEmpty() && !VACIAS.contains(p))
                .collect(Collectors.joining(" "));
    }
}
