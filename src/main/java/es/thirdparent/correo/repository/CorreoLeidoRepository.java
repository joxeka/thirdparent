package es.thirdparent.correo.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.correo.model.EstadoCorreo;

public interface CorreoLeidoRepository extends JpaRepository<CorreoLeido, Long> {

    Optional<CorreoLeido> findByIdAndFamiliaId(Long id, Long familiaId);

    Optional<CorreoLeido> findByFamiliaIdAndMensajeId(Long familiaId, String mensajeId);

    /** Correos leídos antes de guardarse el remitente, para completarlo poco a poco. */
    List<CorreoLeido> findTop10ByFamiliaIdAndRemitenteIsNullOrderByFechaDescIdDesc(Long familiaId);

    List<CorreoLeido> findByFamiliaIdOrderByFechaDescIdDesc(Long familiaId, Pageable pagina);

    List<CorreoLeido> findByFamiliaIdAndEstadoOrderByFechaDescIdDesc(Long familiaId, EstadoCorreo estado);

    List<CorreoLeido> findByFamiliaIdAndEstadoInOrderByFechaAscIdAsc(Long familiaId, Collection<EstadoCorreo> estados);

    long countByFamiliaIdAndEstado(Long familiaId, EstadoCorreo estado);
}
