package es.thirdparent.comedor.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import es.thirdparent.hijos.dto.HijoVista;

/** Lo que comen en el cole un día: una línea por menú, con los hijos que lo comen. */
public record ComidaDelDia(LocalDate fecha, List<Linea> lineas) {

    /** ¿Hay más de un menú ese día? Entonces cada línea dice para quién es. */
    public boolean variosMenus() {
        return lineas.size() > 1;
    }

    /** Un menú un día y quién lo come. */
    public record Linea(String menu, List<HijoVista> hijos, String primero, String segundo, String postre) {

        /** Los platos que trae, en orden y sin los que faltan. */
        public List<String> platos() {
            return Stream.of(primero, segundo, postre).filter(p -> p != null && !p.isBlank()).toList();
        }
    }
}
