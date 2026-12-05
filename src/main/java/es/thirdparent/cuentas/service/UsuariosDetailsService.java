package es.thirdparent.cuentas.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.cuentas.repository.UsuarioRepository;

/** Carga la cuenta para el inicio de sesión. El correo no distingue mayúsculas. */
@Service
public class UsuariosDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarios;

    public UsuariosDetailsService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String correo) {
        return usuarios.findByCorreo(RegistroService.normalizarCorreo(correo))
                .map(UsuarioAutenticado::de)
                .orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada"));
    }
}
