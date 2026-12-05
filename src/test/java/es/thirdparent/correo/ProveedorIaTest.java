package es.thirdparent.correo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.config.CorreoConfig;
import es.thirdparent.correo.service.ClienteAnthropic;
import es.thirdparent.correo.service.ClienteIa;
import es.thirdparent.correo.service.ClienteOpenAi;

/**
 * Spec correo-del-cole, «OpenAI por defecto» y «Anthropic elegido»: el proveedor y su modelo salen de la
 * configuración.
 */
class ProveedorIaTest {

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
            .withUserConfiguration(CorreoConfig.class, RelojConfig.class);

    @Test
    void sinDecirNadaSeUsaOpenAiConSuModelo() {
        contexto.run(c -> {
            assertThat(c.getBean(ClienteIa.class)).isInstanceOf(ClienteOpenAi.class);
            CorreoAjustes ajustes = c.getBean(CorreoAjustes.class);
            assertThat(ajustes.modeloIa()).isEqualTo("gpt-6.2-astra");
            assertThat(ajustes.urlBaseIa()).isEqualTo("https://api.openai.com");
        });
    }

    @Test
    void conAnthropicSeUsaAnthropicConSuModelo() {
        contexto.withPropertyValues("thirdparent.correo.proveedor=anthropic").run(c -> {
            assertThat(c.getBean(ClienteIa.class)).isInstanceOf(ClienteAnthropic.class);
            CorreoAjustes ajustes = c.getBean(CorreoAjustes.class);
            assertThat(ajustes.modeloIa()).isEqualTo("claude-opus-5-5");
            assertThat(ajustes.urlBaseIa()).isEqualTo("https://api.anthropic.com");
        });
    }

    @Test
    void elModeloConfiguradoMandaSobreElDelProveedor() {
        contexto.withPropertyValues("thirdparent.correo.modelo=gpt-6-luna")
                .run(c -> assertThat(c.getBean(CorreoAjustes.class).modeloIa()).isEqualTo("gpt-6-luna"));
    }
}
