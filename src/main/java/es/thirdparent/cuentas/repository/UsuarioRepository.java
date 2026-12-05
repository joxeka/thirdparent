package es.thirdparent.cuentas.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.thirdparent.cuentas.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** El correo se guarda siempre normalizado (sin espacios y en minúsculas). */
    boolean existsByCorreo(String correo);

    Optional<Usuario> findByCorreo(String correo);
}
