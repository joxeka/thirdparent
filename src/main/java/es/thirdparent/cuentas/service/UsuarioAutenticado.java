package es.thirdparent.cuentas.service;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import es.thirdparent.cuentas.model.Rol;
import es.thirdparent.cuentas.model.Usuario;

/**
 * La persona con sesión iniciada. Lleva el id de su familia para que cada consulta se limite a sus datos. Spring
 * Security borra el hash de la contraseña al terminar el inicio de sesión, así que no queda en la sesión. No se
 * escribe en logs: el correo y el nombre son datos personales.
 */
public final class UsuarioAutenticado implements UserDetails, CredentialsContainer {

    private final Long id;
    private final Long familiaId;
    private final String nombre;
    private final String correo;
    private final Rol rol;
    private String contrasenaHash;

    public UsuarioAutenticado(Long id, Long familiaId, String nombre, String correo, String contrasenaHash, Rol rol) {
        this.id = id;
        this.familiaId = familiaId;
        this.nombre = nombre;
        this.correo = correo;
        this.contrasenaHash = contrasenaHash;
        this.rol = rol;
    }

    public static UsuarioAutenticado de(Usuario usuario) {
        return new UsuarioAutenticado(usuario.getId(), usuario.getFamilia().getId(), usuario.getNombre(),
                usuario.getCorreo(), usuario.getContrasenaHash(), usuario.getRol());
    }

    public Long id() {
        return id;
    }

    public Long familiaId() {
        return familiaId;
    }

    public String nombre() {
        return nombre;
    }

    public Rol rol() {
        return rol;
    }

    @Override
    public void eraseCredentials() {
        contrasenaHash = null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() {
        return contrasenaHash;
    }

    @Override
    public String getUsername() {
        return correo;
    }

    @Override
    public String toString() {
        return "UsuarioAutenticado[id=" + id + ", familiaId=" + familiaId + ", rol=" + rol + "]";
    }
}
