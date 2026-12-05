package es.thirdparent.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * Acceso a la web. Las páginas públicas y los estáticos se sirven sin sesión; {@code /admin/**} es solo para
 * ADMIN y el resto exige haber iniciado sesión. CSRF queda activo (lo trae Spring Security por defecto) para
 * toda escritura, también para cerrar la sesión.
 */
@Configuration
public class SeguridadConfig {

    @Bean
    SecurityFilterChain filtroSeguridad(HttpSecurity http, SecurityContextRepository securityContextRepository)
            throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/registro", "/login", "/error").permitAll()
                        .requestMatchers("/css/**", "/js/**", "/fonts/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .securityContext(contexto -> contexto.securityContextRepository(securityContextRepository))
                .formLogin(login -> login
                        .loginPage("/login")
                        .usernameParameter("correo")
                        .passwordParameter("contrasena")
                        .defaultSuccessUrl("/familia")
                        .failureUrl("/login?error"))
                .logout(logout -> logout.logoutSuccessUrl("/"));
        return http.build();
    }

    /** Guarda la sesión de seguridad en la sesión HTTP; el registro la usa para entrar sin pasar por el login. */
    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** Contraseñas cifradas con el algoritmo por defecto de Spring Security (bcrypt), con prefijo de versión. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
