package es.thirdparent.common.web;

/** Destino de vuelta tras una acción: solo rutas locales, para no abrir redirecciones a otros sitios. */
public final class Volver {

    private Volver() {
    }

    public static String a(String volver, String porDefecto) {
        if (volver == null || !volver.startsWith("/") || volver.startsWith("//") || volver.contains("\\")
                || volver.contains("\r") || volver.contains("\n")) {
            return "redirect:" + porDefecto;
        }
        return "redirect:" + volver;
    }
}
