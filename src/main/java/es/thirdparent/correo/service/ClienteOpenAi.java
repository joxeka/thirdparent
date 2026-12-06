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
 * Pide a la API Responses de OpenAI lo que hay que apuntar de un correo, con salida estructurada estricta (un JSON de
 * esquema fijo). Se habla por HTTP, sin SDK. Con {@code store: false}, OpenAI no guarda la conversación.
 */
public class ClienteOpenAi implements ClienteIa {

    /** Incluye el razonamiento del modelo, no solo la respuesta visible. */
    static final int MAX_TOKENS = 32_000;

    private final RestClient rest;
    private final CorreoAjustes ajustes;
    private final JsonMapper json;
    private final PeticionIa comun;

    public ClienteOpenAi(CorreoAjustes ajustes, JsonMapper json, RestClient.Builder restClientIa,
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
        p.putArray("input").addObject().put("role", "user").putArray("content").addObject().put("type", "input_text")
                .put("text", texto);
        return enviar(p);
    }

    private String enviar(ObjectNode peticion) {
        String respuesta;
        try {
            respuesta = rest.post().uri("/v1/responses")
                    .header("Authorization", "Bearer " + ajustes.claveIa())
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
        p.put("instructions", instrucciones);
        p.put("max_output_tokens", MAX_TOKENS);
        p.put("store", false);
        p.putObject("text").putObject("format").put("type", "json_schema").put("name", "apuntar")
                .put("strict", true).set("schema", esquema);
        return p;
    }

    ObjectNode peticion(CorreoEntrante correo, List<Adjunto> adjuntos, List<String> hijos, List<String> apuntado) {
        ObjectNode p = base(PeticionIa.SISTEMA, comun.esquema());
        ArrayNode contenido = p.putArray("input").addObject().put("role", "user").putArray("content");
        for (Adjunto a : adjuntos) {
            String datos = "data:" + a.tipo() + ";base64," + Base64.getEncoder().encodeToString(a.datos());
            if (a.esPdf()) {
                contenido.addObject().put("type", "input_file").put("filename", a.nombre()).put("file_data", datos);
            } else {
                contenido.addObject().put("type", "input_image").put("image_url", datos);
            }
        }
        contenido.addObject().put("type", "input_text").put("text", comun.texto(correo, hijos, apuntado));
        return p;
    }

    private String leer(String respuesta) {
        JsonNode r;
        try {
            r = json.readTree(respuesta);
        } catch (JacksonException e) {
            throw new IaNoDisponibleException("La respuesta del servicio de IA no se entiende", e);
        }
        String estado = r.path("status").asString("");
        if (!"completed".equals(estado)) {
            throw new IaNoDisponibleException("El servicio de IA no ha terminado la respuesta (" + estado + ")");
        }
        for (JsonNode salida : r.path("output")) {
            if (!"message".equals(salida.path("type").asString(""))) {
                continue;
            }
            for (JsonNode parte : salida.path("content")) {
                switch (parte.path("type").asString("")) {
                    case "output_text" -> {
                        return parte.path("text").asString("");
                    }
                    case "refusal" -> throw new IaNoDisponibleException("El servicio de IA no ha querido leerlo");
                    default -> {
                    }
                }
            }
        }
        throw new IaNoDisponibleException("El servicio de IA no ha devuelto nada que leer");
    }
}
