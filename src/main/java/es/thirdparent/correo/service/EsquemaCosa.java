package es.thirdparent.correo.service;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.pendientes.model.TipoPendiente;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Esquema JSON de una {@link Extraccion.Cosa}: lo que la IA devuelve para apuntar en la agenda o en lo que hay que
 * preparar. Lo comparten la lectura del correo y el asistente.
 */
public final class EsquemaCosa {

    private EsquemaCosa() {
    }

    public static ObjectNode cosa(JsonMapper json) {
        ObjectNode cosa = objeto(json);
        ObjectNode props = cosa.putObject("properties");
        props.putObject("clase").put("type", "string").putArray("enum").add("agenda").add("pendiente");
        props.putObject("titulo").put("type", "string");
        Set<String> nombresDeTipos = new LinkedHashSet<>();
        Arrays.stream(TipoAgenda.values()).map(Enum::name).forEach(nombresDeTipos::add);
        Arrays.stream(TipoPendiente.values()).map(Enum::name).forEach(nombresDeTipos::add);
        ArrayNode tipos = props.putObject("tipo").put("type", "string").putArray("enum");
        nombresDeTipos.forEach(tipos::add);
        props.set("fecha", textoONulo(json));
        props.set("hora_inicio", textoONulo(json));
        props.set("hora_fin", textoONulo(json));
        props.putObject("hijos").put("type", "array").putObject("items").put("type", "string");
        props.putObject("material").put("type", "array").putObject("items").put("type", "string");
        ObjectNode ligada = props.putObject("ligada_a");
        ligada.putArray("anyOf").add(json.createObjectNode().put("type", "integer"))
                .add(json.createObjectNode().put("type", "null"));
        props.set("notas", textoONulo(json));
        requeridos(cosa, "clase", "titulo", "tipo", "fecha", "hora_inicio", "hora_fin", "hijos", "material",
                "ligada_a", "notas");
        return cosa;
    }

    /** Objeto sin propiedades de más, como pide la salida estructurada estricta. */
    public static ObjectNode objeto(JsonMapper json) {
        return json.createObjectNode().put("type", "object").put("additionalProperties", false);
    }

    public static ObjectNode textoONulo(JsonMapper json) {
        ObjectNode n = json.createObjectNode();
        n.putArray("anyOf").add(json.createObjectNode().put("type", "string"))
                .add(json.createObjectNode().put("type", "null"));
        return n;
    }

    public static void requeridos(ObjectNode objeto, String... campos) {
        ArrayNode r = objeto.putArray("required");
        for (String c : campos) {
            r.add(c);
        }
    }
}
