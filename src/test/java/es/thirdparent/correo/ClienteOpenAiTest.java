package es.thirdparent.correo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.unit.DataSize;
import org.springframework.web.client.RestClient;

import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.config.ProveedorIa;
import es.thirdparent.correo.service.Adjunto;
import es.thirdparent.correo.service.ClienteOpenAi;
import es.thirdparent.correo.service.CorreoEntrante;
import es.thirdparent.correo.service.Extraccion;
import es.thirdparent.correo.service.IaNoDisponibleException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Spec correo-del-cole, «Qué se envía y qué se guarda», «Fecha relativa» y «OpenAI por defecto»: la
 * llamada a la API Responses con respuestas grabadas. Nunca se llama al servicio real.
 */
class ClienteOpenAiTest {

    private static final String URL = "https://ia.prueba";
    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), RelojConfig.ZONA);
    private static final CorreoAjustes.PrimeraLectura PRIMERA = new CorreoAjustes.PrimeraLectura(7, 25, 30, 200,
            List.of());

    private final JsonMapper json = JsonMapper.builder().build();
    private final CorreoAjustes ajustes = new CorreoAjustes(ProveedorIa.OPENAI, "clave-de-prueba", "cifrado", "",
            URL, Duration.ofMinutes(15), PRIMERA, DataSize.ofMegabytes(10), 3,
            new CorreoAjustes.Imap("localhost", 993, true, Duration.ofSeconds(5)), List.of());
    private MockRestServiceServer servidor;
    private ClienteOpenAi ia;

    /** Lunes 14 de diciembre de 2026, 08:30 en Madrid. */
    private final CorreoEntrante correo = new CorreoEntrante(7, "<a@cole.es>", Instant.parse("2026-12-14T07:30:00Z"),
            "Excursión", "El jueves que viene vamos a la granja.", List.of(), "https://mail.google.com/x");

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        ia = new ClienteOpenAi(ajustes, json, builder, HOY);
    }

    private static String respuesta(String salida) {
        return """
                {"id":"resp_1","object":"response","status":"completed","model":"gpt-6.2-astra",
                 "output":[{"type":"reasoning","id":"rs_1","summary":[]},
                   {"type":"message","id":"msg_1","role":"assistant","status":"completed",
                    "content":[{"type":"output_text","text":%s,"annotations":[]}]}],
                 "usage":{"input_tokens":10,"output_tokens":10}}
                """.formatted(JsonMapper.builder().build().writeValueAsString(salida));
    }

    /**
     * Spec correo-del-cole, «Adjunto que no se envía» (lo que llega a la IA), «Qué se envía y qué se guarda» y
     * «OpenAI por defecto»: solo fecha, asunto, texto, adjuntos admitidos y nombres de los hijos, con salida
     * estructurada estricta y sin que OpenAI guarde la conversación.
     */
    @Test
    void enviaSoloLoQueDiceLaSpecYLeeLaSalidaEstructurada() throws Exception {
        AtomicReference<String> cuerpo = new AtomicReference<>();
        servidor.expect(requestTo(URL + "/v1/responses"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer clave-de-prueba"))
                .andExpect(peticion -> cuerpo.set(((MockClientHttpRequest) peticion).getBodyAsString()))
                .andRespond(withSuccess(respuesta("""
                        {"cosas":[{"clase":"agenda","titulo":"Excursión a la granja","tipo":"COLE",
                          "fecha":"2026-12-17","hora_inicio":"09:00","hora_fin":null,"hijos":["Lucía"],
                          "material":[],"ligada_a":null,"notas":null}],
                         "por_revisar":[],"nada_que_apuntar":false}
                        """), MediaType.APPLICATION_JSON));
        Adjunto pdf = new Adjunto("circular.pdf", "application/pdf", 3, new byte[] {1, 2, 3});
        Adjunto foto = new Adjunto("menu.png", "image/png", 3, new byte[] {4, 5, 6});

        Extraccion e = ia.extraer(correo, List.of(pdf, foto), List.of("Lucía", "Mario"), List.of());

        servidor.verify();
        assertThat(e.cosas()).singleElement().satisfies(c -> {
            assertThat(c.titulo()).isEqualTo("Excursión a la granja");
            assertThat(c.fecha()).isEqualTo("2026-12-17");
            assertThat(c.hijos()).containsExactly("Lucía");
        });
        JsonNode p = json.readTree(cuerpo.get());
        assertThat(p.path("model").asString()).isEqualTo("gpt-6.2-astra");
        assertThat(p.path("store").asBoolean(true)).isFalse();
        JsonNode formato = p.path("text").path("format");
        assertThat(formato.path("type").asString()).isEqualTo("json_schema");
        assertThat(formato.path("strict").asBoolean()).isTrue();
        assertThat(formato.path("schema").path("additionalProperties").asBoolean(true)).isFalse();
        assertThat(p.path("instructions").asString()).contains("no la inventes");
        JsonNode contenido = p.path("input").get(0).path("content");
        assertThat(contenido).hasSize(3);
        assertThat(contenido.get(0).path("type").asString()).isEqualTo("input_file");
        assertThat(contenido.get(0).path("filename").asString()).isEqualTo("circular.pdf");
        assertThat(contenido.get(0).path("file_data").asString()).isEqualTo("data:application/pdf;base64,AQID");
        assertThat(contenido.get(1).path("type").asString()).isEqualTo("input_image");
        assertThat(contenido.get(1).path("image_url").asString()).isEqualTo("data:image/png;base64,BAUG");
        String texto = contenido.get(2).path("text").asString();
        assertThat(texto).contains("Asunto: Excursión").contains("El jueves que viene vamos a la granja.")
                .contains("Hijos de la familia, con sus pistas para reconocerlos: Lucía; Mario")
                .contains("Fecha del correo: lunes, 14 de diciembre de 2026, 08:30 (hora de Madrid)");
        assertThat(cuerpo.get()).doesNotContain("mail.google.com").doesNotContain("a@cole.es");
    }

    @Test
    void unFalloDelServicioSeAvisaParaReintentar() {
        servidor.expect(requestTo(URL + "/v1/responses")).andRespond(withServerError());

        assertThatThrownBy(() -> ia.extraer(correo, List.of(), List.of(), List.of()))
                .isInstanceOf(IaNoDisponibleException.class);
    }

    @Test
    void unaRespuestaIncompletaNoSeUsa() {
        servidor.expect(requestTo(URL + "/v1/responses")).andRespond(withSuccess("""
                {"status":"incomplete","incomplete_details":{"reason":"max_output_tokens"},
                 "output":[{"type":"message","content":[{"type":"output_text","text":"{\\"cosas\\":["}]}]}
                """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> ia.extraer(correo, List.of(), List.of(), List.of()))
                .isInstanceOf(IaNoDisponibleException.class);
    }

    @Test
    void unRechazoNoSeUsa() {
        servidor.expect(requestTo(URL + "/v1/responses")).andRespond(withSuccess("""
                {"status":"completed",
                 "output":[{"type":"message","content":[{"type":"refusal","refusal":"No puedo."}]}]}
                """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> ia.extraer(correo, List.of(), List.of(), List.of()))
                .isInstanceOf(IaNoDisponibleException.class);
    }

    /** Spec asistente, «Qué se envía»: la petición genérica lleva solo las instrucciones, el texto y el esquema. */
    @Test
    void responderEnviaSoloElTextoYDevuelveLaSalida() throws Exception {
        AtomicReference<String> cuerpo = new AtomicReference<>();
        servidor.expect(requestTo(URL + "/v1/responses"))
                .andExpect(peticion -> cuerpo.set(((MockClientHttpRequest) peticion).getBodyAsString()))
                .andRespond(withSuccess(respuesta("{\"ok\":true}"), MediaType.APPLICATION_JSON));

        String salida = ia.responder("Instrucciones", "La frase", json.createObjectNode().put("type", "object"));

        assertThat(salida).isEqualTo("{\"ok\":true}");
        JsonNode p = json.readTree(cuerpo.get());
        assertThat(p.path("instructions").asString()).isEqualTo("Instrucciones");
        assertThat(p.path("store").asBoolean()).isFalse();
        assertThat(p.path("input").get(0).path("content")).hasSize(1);
        assertThat(p.path("input").get(0).path("content").get(0).path("text").asString()).isEqualTo("La frase");
        assertThat(p.path("text").path("format").path("strict").asBoolean()).isTrue();
    }
}
