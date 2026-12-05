package es.thirdparent.hijos.dto;

import java.util.ArrayList;
import java.util.List;

import es.thirdparent.hijos.model.Hijo;

/** Un hijo con sus pistas, tal como se le presenta al servicio de IA para reconocer de quién es un correo. */
public record HijoPistas(Long id, String nombre, String curso, String tutor, String actividades, String otraPista) {

    public static HijoPistas de(Hijo h) {
        return new HijoPistas(h.getId(), h.getNombre(), h.getCurso(), h.getTutor(), h.getActividades(),
                h.getOtraPista());
    }

    /** «Lucía (curso y clase: 3º B de Primaria; tutor o tutora: Ana Ruiz)», o solo el nombre si no tiene pistas. */
    public String descripcion() {
        List<String> pistas = new ArrayList<>();
        anadir(pistas, "curso y clase", curso);
        anadir(pistas, "tutor o tutora", tutor);
        anadir(pistas, "extraescolares y actividades", actividades);
        anadir(pistas, "otra pista", otraPista);
        return pistas.isEmpty() ? nombre : nombre + " (" + String.join("; ", pistas) + ")";
    }

    private static void anadir(List<String> pistas, String que, String valor) {
        if (valor != null && !valor.isBlank()) {
            pistas.add(que + ": " + valor.strip());
        }
    }
}
