package es.thirdparent.hijos.dto;

import java.util.List;

/**
 * Borde en rayas para lo que es de varios hijos: una raya de cada color, por orden, y vuelta a empezar. Las rayas
 * son anchas para que no se repitan tanto y se lean bien con dos hijos o con más.
 */
public final class Rayas {

    /** Ancho de cada raya, en píxeles. */
    static final int ANCHO = 22;

    private Rayas() {
    }

    /** El estilo con la variable {@code --rayas}, o {@code null} si es de un solo hijo o de toda la familia. */
    public static String de(List<HijoVista> hijos) {
        if (hijos == null || hijos.size() < 2) {
            return null;
        }
        StringBuilder css = new StringBuilder("--rayas: repeating-linear-gradient(-45deg");
        for (int i = 0; i < hijos.size(); i++) {
            String color = hijos.get(i).color();
            if (color == null || !color.matches("[a-z]+")) {
                return null;
            }
            css.append(", var(--hijo-").append(color).append("-f) ")
                    .append(i * ANCHO).append("px ").append((i + 1) * ANCHO).append("px");
        }
        return css.append(")").toString();
    }
}
