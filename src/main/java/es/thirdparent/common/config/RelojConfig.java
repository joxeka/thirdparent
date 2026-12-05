package es.thirdparent.common.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Reloj de la aplicación en la zona de Madrid; las pruebas pueden sustituirlo por uno fijo. */
@Configuration
public class RelojConfig {

    public static final ZoneId ZONA = ZoneId.of("Europe/Madrid");

    @Bean
    Clock reloj() {
        return Clock.system(ZONA);
    }
}
