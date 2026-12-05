package es.thirdparent.correo.model;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Una cosa que la IA sacó de un correo pero no se pudo apuntar sola. Se guarda para que la familia la apunte desde
 * la revisión con los campos rellenos. Fechas y horas en ISO, o {@code null}.
 *
 * @param clase {@code agenda} o {@code pendiente}
 * @param hijos ids de los hijos de la familia a los que afecta
 * @param apuntada si la familia ya la ha apuntado desde la revisión
 */
public record Sugerencia(String clase, String titulo, String tipo, String fecha, String horaInicio, String horaFin,
        List<Long> hijos, String notas, List<String> material, boolean apuntada) {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<Sugerencia>> LISTA = new TypeReference<>() {
    };

    public Sugerencia {
        hijos = hijos == null ? List.of() : List.copyOf(hijos);
        material = material == null ? List.of() : List.copyOf(material);
    }

    public boolean esAgenda() {
        return "agenda".equals(clase);
    }

    public Sugerencia marcarApuntada() {
        return new Sugerencia(clase, titulo, tipo, fecha, horaInicio, horaFin, hijos, notas, material, true);
    }

    /** En JSON, sin pasar de {@code max} caracteres: si no caben todas, se quedan las primeras. */
    static String aJson(List<Sugerencia> sugerencias, int max) {
        List<Sugerencia> caben = new ArrayList<>(sugerencias);
        while (!caben.isEmpty()) {
            String json = JSON.writeValueAsString(caben);
            if (json.length() <= max) {
                return json;
            }
            caben.removeLast();
        }
        return null;
    }

    static List<Sugerencia> deJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return JSON.readValue(json, LISTA);
        } catch (JacksonException e) {
            return List.of();
        }
    }
}
