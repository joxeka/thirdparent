package es.thirdparent.correo.config;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

import es.thirdparent.correo.service.ClienteAnthropic;
import es.thirdparent.correo.service.ClienteIa;
import es.thirdparent.correo.service.ClienteOpenAi;
import tools.jackson.databind.json.JsonMapper;

/** Activa los ajustes del correo, la lectura programada de los buzones y el cliente del servicio de IA elegido. */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(CorreoAjustes.class)
public class CorreoConfig {

    /** Cliente HTTP para la IA: leer un PDF largo puede tardar, así que se espera hasta tres minutos. */
    @Bean
    RestClient.Builder restClientIa() {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
        fabrica.setReadTimeout(Duration.ofMinutes(3));
        return RestClient.builder().requestFactory(fabrica);
    }

    /** El cliente del proveedor de {@code IA_PROVEEDOR}. */
    @Bean
    ClienteIa clienteIa(CorreoAjustes ajustes, JsonMapper json, RestClient.Builder restClientIa, Clock reloj) {
        return switch (ajustes.proveedorIa()) {
            case OPENAI -> new ClienteOpenAi(ajustes, json, restClientIa, reloj);
            case ANTHROPIC -> new ClienteAnthropic(ajustes, json, restClientIa, reloj);
        };
    }
}
