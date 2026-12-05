package es.thirdparent.common.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.time.Clock;
import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.cuentas.model.Rol;
import es.thirdparent.cuentas.service.UsuarioAutenticado;

/** Sesión de José Carlos en la familia 1 y un reloj fijo en el lunes 14 de diciembre de 2026, para las pruebas web. */
@TestConfiguration
public class SesionDePrueba {

    public static final Long FAMILIA = 1L;

    public static RequestPostProcessor sesion() {
        return user(new UsuarioAutenticado(1L, FAMILIA, "José Carlos", "jc@ejemplo.es", "{noop}x", Rol.FAMILIA));
    }

    @Bean
    Clock reloj() {
        return Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), RelojConfig.ZONA);
    }
}
