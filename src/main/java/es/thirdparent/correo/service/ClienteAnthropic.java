package es.thirdparent.correo.service;

import java.time.Clock;
import java.util.Base64;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import es.thirdparent.correo.config.CorreoAjustes;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Pide a la API de mensajes de Anthropic lo que hay que apuntar de un correo, con salida estructurada (un JSON de
 * esquema fijo). Se habla por HTTP, sin SDK, para no añadir otra dependencia por una sola llamada.
 * <p>
 * Solo se envía lo que dice la spec: fecha, asunto, texto y adjuntos admitidos del correo, y los nombres de los
 * hijos. Ni la petición ni la respuesta se registran en los logs.
 */
public class ClienteAnthropic implements ClienteIa {

    static final String VERSION_API = "2026-10-21";
    static final int MAX_TOKENS = 16_000;

    private final RestClient rest;
    private final CorreoAjustes ajustes;
    private final JsonMapper json;
    private final PeticionIa comun;

    public ClienteAnthropic(CorreoAjustes ajustes, JsonMapper json, RestClient.Builder restClientIa,
            Clock reloj) {
        this.ajustes = ajustes;
        this.json = json;
        this.comun = new PeticionIa(json, reloj);
        this.rest = restClientIa.clone().baseUrl(ajustes.urlBaseIa()).build();
    }

    @Override
    public Extraccion extraer(CorreoEntrante correo, List<Adjunto> adjuntos, List<String> hijos,
            List<String> apuntado) {
        return comun.extraccion(enviar(peticion(correo, adjuntos, hijos, apuntado)));
    }

    @Override
    public String responder(String instrucciones, String texto, ObjectNode esquema) {
        ObjectNode p = base(instrucciones, esquema);
        p.putArray("messages").addObject().put("role", "user").putArray("content").addObject().put("type", "text")
                .put("text", texto);
        return enviar(p);
    }

    private String enviar(ObjectNode peticion) {
        String respuesta;
        try {
            respuesta = rest.post().uri("/v1/messages")
                    .header("x-api-key", ajustes.claveIa())
                    .header("anthropic-version", VERSION_API)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json.writeValueAsString(peticion))
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException e) {
            throw new IaNoDisponibleException("El servicio de IA no ha respondido", e);
        }
        return leer(respuesta);
    }

    private ObjectNode base(String instrucciones, ObjectNode esquema) {
        ObjectNode p = json.createObjectNode();
        p.put("model", ajustes.modeloIa());
        p.put("max_tokens", MAX_TOKENS);
        p.put("system", instrucciones);
        p.putObject("output_config").putObject("format").put("type", "json_schema").set("schema", esquema);
        return p;
    }

    ObjectNode peticion(CorreoEntrante correo, List<Adjunto> adjuntos, List<String> hijos, List<String> apuntado) {
        ObjectNode p = base(PeticionIa.SISTEMA, comun.esquema());
        ArrayNode contenido = p.putArray("messages").addObject().put("role", "user").putArray("content");
        for (Adjunto a : adjuntos) {
            ObjectNode bloque = contenido.addObject().put("type", a.esPdf() ? "document" : "image");
            bloque.putObject("source").put("type", "base64").put("media_type", a.tipo())
                    .put("data", Base64.getEncoder().encodeToString(a.datos()));
            if (a.esPdf()) {
                bloque.put("title", a.nombre());
            }
        }
        contenido.addObject().put("type", "text").put("text", comun.texto(correo, hijos, apuntado));
        return p;
    }

    private String leer(String respuesta) {
        try {
            JsonNode r = json.readTree(respuesta);
            String parada = r.path("stop_reason").asString("");
            if (!"end_turn".equals(parada)) {
                throw new IaNoDisponibleException("El servicio de IA no ha terminado la respuesta (" + parada + ")");
            }
            for (JsonNode bloque : r.path("content")) {
                if ("text".equals(bloque.path("type").asString(""))) {
                    return bloque.path("text").asString("");
                }
            }
            throw new IaNoDisponibleException("El servicio de IA no ha devuelto nada que leer");
        } catch (JacksonException e) {
            throw new IaNoDisponibleException("La respuesta del servicio de IA no se entiende", e);
        }
    }

}
