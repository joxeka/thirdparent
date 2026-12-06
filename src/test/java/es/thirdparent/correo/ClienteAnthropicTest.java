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
import es.thirdparent.correo.service.ClienteAnthropic;
import es.thirdparent.correo.service.CorreoEntrante;
import es.thirdparent.correo.service.Extraccion;
import es.thirdparent.correo.service.IaNoDisponibleException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Spec correo-del-cole, «Qué se envía y qué se guarda» y «Fecha relativa» (lo que se le dice a la IA): la llamada a
 * la API de mensajes de Anthropic con respuestas grabadas. Nunca se llama al servicio real.
 */
class ClienteAnthropicTest {

    private static final String URL = "https://ia.prueba";
    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), RelojConfig.ZONA);
    private static final CorreoAjustes.PrimeraLectura PRIMERA = new CorreoAjustes.PrimeraLectura(7, 25, 30, 200,
            List.of());

    private final JsonMapper json = JsonMapper.builder().build();
    private final CorreoAjustes ajustes = new CorreoAjustes(ProveedorIa.ANTHROPIC, "clave-de-prueba", "cifrado",
            "claude-opus-5-5", URL,
            Duration.ofMinutes(15), PRIMERA, DataSize.ofMegabytes(10), 3,
            new CorreoAjustes.Imap("localhost", 993, true, Duration.ofSeconds(5)), List.of());
    private MockRestServiceServer servidor;
    private ClienteAnthropic ia;

    /** Lunes 14 de diciembre de 2026, 08:30 en Madrid. */
    private final CorreoEntrante correo = new CorreoEntrante(7, "<a@cole.es>", Instant.parse("2026-12-14T07:30:00Z"),
            "Excursión", "El jueves que viene vamos a la granja.", List.of(), "https://mail.google.com/x");

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        ia = new ClienteAnthropic(ajustes, json, builder, HOY);
    }

    private static String respuesta(String salida) {
        return """
                {"id":"msg_1","type":"message","role":"assistant","model":"claude-opus-5-5",
                 "stop_reason":"end_turn",
                 "content":[{"type":"thinking","thinking":"","signature":"x"},{"type":"text","text":%s}],
                 "usage":{"input_tokens":10,"output_tokens":10}}
                """.formatted(JsonMapper.builder().build().writeValueAsString(salida));
    }

    /**
     * Spec correo-del-cole, «Adjunto que no se envía» (lo que llega a la IA) y «Qué se envía y qué se guarda»: solo
     * fecha, asunto, texto, adjuntos admitidos y nombres de los hijos, con salida estructurada.
     */
    @Test
    void enviaSoloLoQueDiceLaSpecYLeeLaSalidaEstructurada() throws Exception {
        AtomicReference<String> cuerpo = new AtomicReference<>();
        servidor.expect(requestTo(URL + "/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "clave-de-prueba"))
                .andExpect(header("anthropic-version", "2026-10-21"))
                .andExpect(peticion -> cuerpo.set(((MockClientHttpRequest) peticion).getBodyAsString()))
                .andRespond(withSuccess(respuesta("""
                        {"cosas":[{"clase":"agenda","titulo":"Excursión a la granja","tipo":"COLE",
                          "fecha":"2026-12-17","hora_inicio":"09:00","hora_fin":null,"hijos":["Lucía"],
                          "material":[],"ligada_a":null,"notas":null}],
                         "por_revisar":[],"nada_que_apuntar":false}
                        """), MediaType.APPLICATION_JSON));
        Adjunto pdf = new Adjunto("circular.pdf", "application/pdf", 3, new byte[] {1, 2, 3});

        Extraccion e = ia.extraer(correo, List.of(pdf), List.of("Lucía", "Mario"),
                List.of("A1 | agenda | COLE | 2026-12-12 | 09:00 | Excursión al Planetario | Lucía"));

        servidor.verify();
        assertThat(e.cosas()).singleElement().satisfies(c -> {
            assertThat(c.titulo()).isEqualTo("Excursión a la granja");
            assertThat(c.fecha()).isEqualTo("2026-12-17");
            assertThat(c.hijos()).containsExactly("Lucía");
        });
        JsonNode p = json.readTree(cuerpo.get());
        assertThat(p.path("model").asString()).isEqualTo("claude-opus-5-5");
        assertThat(p.path("output_config").path("format").path("type").asString()).isEqualTo("json_schema");
        assertThat(p.has("tool_choice")).isFalse();
        assertThat(p.has("temperature")).isFalse();
        JsonNode contenido = p.path("messages").get(0).path("content");
        assertThat(contenido).hasSize(2);
        assertThat(contenido.get(0).path("type").asString()).isEqualTo("document");
        assertThat(contenido.get(0).path("source").path("media_type").asString()).isEqualTo("application/pdf");
        assertThat(contenido.get(0).path("source").path("data").asString()).isEqualTo("AQID");
        String texto = contenido.get(1).path("text").asString();
        assertThat(texto).contains("Asunto: Excursión").contains("El jueves que viene vamos a la granja.")
                .contains("Hijos de la familia, con sus pistas para reconocerlos: Lucía; Mario")
                .contains("A1 | agenda | COLE | 2026-12-12 | 09:00 | Excursión al Planetario | Lucía");
        // Spec correo-del-cole, «Lo ya apuntado viaja con el correo»: la IA dice qué hace con cada cosa.
        JsonNode cosa = p.path("output_config").path("format").path("schema").path("properties").path("cosas")
                .path("items");
        assertThat(cosa.path("required").toString()).contains("\"decision\"").contains("\"apuntada\"");
        // Nada más de la familia: ni la dirección del buzón ni el enlace ni el identificador del correo.
        assertThat(cuerpo.get()).doesNotContain("mail.google.com").doesNotContain("a@cole.es");
    }

    /** Spec correo-del-cole, «Fecha relativa»: la IA recibe la fecha del correo en la hora de Madrid. */
    @Test
    void laIaSabeLaFechaDelCorreoEnHoraDeMadrid() throws Exception {
        AtomicReference<String> cuerpo = new AtomicReference<>();
        servidor.expect(requestTo(URL + "/v1/messages"))
                .andExpect(peticion -> cuerpo.set(((MockClientHttpRequest) peticion).getBodyAsString()))
                .andRespond(withSuccess(respuesta("{\"cosas\":[],\"por_revisar\":[],\"nada_que_apuntar\":true}"),
                        MediaType.APPLICATION_JSON));

        Extraccion e = ia.extraer(correo, List.of(), List.of(), List.of());

        assertThat(e.nadaQueApuntar()).isTrue();
        JsonNode p = json.readTree(cuerpo.get());
        assertThat(p.path("messages").get(0).path("content").get(0).path("text").asString())
                .contains("Fecha del correo: lunes, 14 de diciembre de 2026, 08:30 (hora de Madrid)");
        assertThat(p.path("system").asString()).contains("se cuentan desde la fecha del correo")
                .contains("no la inventes");
    }

    @Test
    void unFalloDelServicioSeAvisaParaReintentar() {
        servidor.expect(requestTo(URL + "/v1/messages")).andRespond(withServerError());

        assertThatThrownBy(() -> ia.extraer(correo, List.of(), List.of(), List.of()))
                .isInstanceOf(IaNoDisponibleException.class);
    }

    @Test
    void unaRespuestaCortadaNoSeUsa() {
        servidor.expect(requestTo(URL + "/v1/messages")).andRespond(withSuccess("""
                {"stop_reason":"max_tokens","content":[{"type":"text","text":"{\\"cosas\\":["}]}
                """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> ia.extraer(correo, List.of(), List.of(), List.of()))
                .isInstanceOf(IaNoDisponibleException.class);
    }

    /** Spec asistente, «Qué se envía», con Anthropic. */
    @Test
    void responderEnviaSoloElTextoYDevuelveLaSalida() throws Exception {
        AtomicReference<String> cuerpo = new AtomicReference<>();
        servidor.expect(requestTo(URL + "/v1/messages"))
                .andExpect(peticion -> cuerpo.set(((MockClientHttpRequest) peticion).getBodyAsString()))
                .andRespond(withSuccess(respuesta("{\"ok\":true}"), MediaType.APPLICATION_JSON));

        String salida = ia.responder("Instrucciones", "La frase", json.createObjectNode().put("type", "object"));

        assertThat(salida).isEqualTo("{\"ok\":true}");
        JsonNode p = json.readTree(cuerpo.get());
        assertThat(p.path("system").asString()).isEqualTo("Instrucciones");
        assertThat(p.path("messages").get(0).path("content")).hasSize(1);
        assertThat(p.path("messages").get(0).path("content").get(0).path("text").asString()).isEqualTo("La frase");
    }
}
