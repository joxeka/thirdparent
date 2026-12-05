package es.thirdparent.cuentas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import es.thirdparent.cuentas.dto.RegistroForm;
import es.thirdparent.cuentas.model.Familia;
import es.thirdparent.cuentas.model.Rol;
import es.thirdparent.cuentas.model.Usuario;
import es.thirdparent.cuentas.repository.FamiliaRepository;
import es.thirdparent.cuentas.repository.UsuarioRepository;
import es.thirdparent.cuentas.service.CorreoYaRegistradoException;
import es.thirdparent.cuentas.service.RegistroService;
import es.thirdparent.cuentas.service.UsuarioAutenticado;

/** Spec cuentas: reglas del alta de la familia, sin base de datos. */
class RegistroServiceTest {

    private static final Instant AHORA = Instant.parse("2026-12-05T11:00:00Z");

    private final FamiliaRepository familias = mock(FamiliaRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private RegistroService servicio;

    @BeforeEach
    void preparar() {
        servicio = new RegistroService(familias, usuarios, encoder, Clock.fixed(AHORA, ZoneId.of("Europe/Madrid")));
        when(familias.save(any())).thenAnswer(i -> {
            Familia f = i.getArgument(0);
            ReflectionTestUtils.setField(f, "id", 7L);
            return f;
        });
        when(usuarios.saveAndFlush(any())).thenAnswer(i -> {
            Usuario u = i.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 3L);
            return u;
        });
    }

    private static RegistroForm form(String nombre, String correo, String contrasena) {
        RegistroForm f = new RegistroForm();
        f.setNombre(nombre);
        f.setCorreo(correo);
        f.setContrasena(contrasena);
        f.setAceptaPrivacidad(true);
        return f;
    }

    /** Spec cuentas, «Registro correcto» y «Contraseña no legible»: familia nueva y contraseña cifrada. */
    @Test
    void creaLaFamiliaConLaPersonaComoPrimerMiembro() {
        UsuarioAutenticado resultado = servicio.registrar(form("  Ana  ", " Ana@Ejemplo.es ", "una-clave-larga"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).saveAndFlush(guardado.capture());
        Usuario u = guardado.getValue();
        assertThat(u.getNombre()).isEqualTo("Ana");
        assertThat(u.getCorreo()).isEqualTo("ana@ejemplo.es");
        assertThat(u.getRol()).isEqualTo(Rol.FAMILIA);
        assertThat(u.getPrivacidadAceptadaEn()).isEqualTo(AHORA);
        assertThat(u.getContrasenaHash()).isNotEqualTo("una-clave-larga").startsWith("{bcrypt}");
        assertThat(encoder.matches("una-clave-larga", u.getContrasenaHash())).isTrue();
        assertThat(resultado.familiaId()).isEqualTo(7L);
        assertThat(resultado.getPassword()).isNull();
    }

    /** Spec cuentas, «Correo repetido con otras mayúsculas». */
    @Test
    void rechazaUnCorreoYaRegistrado() {
        when(usuarios.existsByCorreo("ana@ejemplo.es")).thenReturn(true);

        assertThatThrownBy(() -> servicio.registrar(form("Ana", " Ana@Ejemplo.es ", "una-clave-larga")))
                .isInstanceOf(CorreoYaRegistradoException.class);
        verify(familias, never()).save(any());
    }
}
