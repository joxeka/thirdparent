package es.thirdparent.correo.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.correo.model.ConexionCorreo;
import es.thirdparent.correo.model.EstadoConexion;

public interface ConexionCorreoRepository extends JpaRepository<ConexionCorreo, Long> {

    Optional<ConexionCorreo> findByFamiliaId(Long familiaId);

    List<ConexionCorreo> findByEstadoAndEtiquetaIsNotNull(EstadoConexion estado);

    /**
     * Hasta dónde se ha leído. Solo si la conexión sigue existiendo con esa etiqueta: si la familia la ha
     * desconectado o ha cambiado de etiqueta mientras se leía, no se toca.
     */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ConexionCorreo c set c.uidValidity = :uidValidity, c.ultimoUid = :ultimoUid,
                c.ultimaLectura = :cuando
            where c.id = :id and c.etiqueta = :etiqueta
            """)
    int avanzar(@Param("id") Long id, @Param("etiqueta") String etiqueta, @Param("uidValidity") long uidValidity,
            @Param("ultimoUid") long ultimoUid, @Param("cuando") Instant cuando);

    /** Google ha dejado de aceptar la contraseña; si la familia ha vuelto a conectar entretanto, no se toca. */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ConexionCorreo c set c.estado = es.thirdparent.correo.model.EstadoConexion.CAIDA
            where c.id = :id and c.contrasenaCifrada = :cifrada
            """)
    int caer(@Param("id") Long id, @Param("cifrada") String contrasenaCifrada);
}
