package es.thirdparent.cuentas.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.cuentas.dto.RegistroForm;
import es.thirdparent.cuentas.model.Familia;
import es.thirdparent.cuentas.model.Rol;
import es.thirdparent.cuentas.model.Usuario;
import es.thirdparent.cuentas.repository.FamiliaRepository;
import es.thirdparent.cuentas.repository.UsuarioRepository;

/** Alta de una familia nueva con la persona que se registra como primer miembro. */
@Service
public class RegistroService {

    private final FamiliaRepository familias;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final Clock reloj;

    public RegistroService(FamiliaRepository familias, UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
            Clock reloj) {
        this.familias = familias;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.reloj = reloj;
    }

    /** Correo sin espacios en los extremos y en minúsculas: así se guarda y así se busca. */
    public static String normalizarCorreo(String correo) {
        return correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
    }

    /**
     * Crea la familia y su primer miembro con un formulario ya validado.
     *
     * @throws CorreoYaRegistradoException si el correo ya tiene cuenta
     */
    @Transactional
    public UsuarioAutenticado registrar(RegistroForm form) {
        String correo = normalizarCorreo(form.getCorreo());
        if (usuarios.existsByCorreo(correo)) {
            throw new CorreoYaRegistradoException();
        }
        Instant ahora = reloj.instant();
        Familia familia = familias.save(new Familia(ahora));
        Usuario usuario = new Usuario(familia, form.getNombre().strip(), correo,
                passwordEncoder.encode(form.getContrasena()), Rol.FAMILIA, ahora);
        try {
            usuario = usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            // Dos registros a la vez con el mismo correo: la restricción única decide.
            throw new CorreoYaRegistradoException();
        }
        UsuarioAutenticado autenticado = UsuarioAutenticado.de(usuario);
        autenticado.eraseCredentials();
        return autenticado;
    }
}
