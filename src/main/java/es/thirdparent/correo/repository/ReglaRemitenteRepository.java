package es.thirdparent.correo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import es.thirdparent.correo.model.ReglaRemitente;

public interface ReglaRemitenteRepository extends JpaRepository<ReglaRemitente, Long> {

    @EntityGraph(attributePaths = "hijos")
    Optional<ReglaRemitente> findByFamiliaIdAndRemitente(Long familiaId, String remitente);

    @EntityGraph(attributePaths = "hijos")
    List<ReglaRemitente> findByFamiliaIdOrderByRemitenteAsc(Long familiaId);

    Optional<ReglaRemitente> findByIdAndFamiliaId(Long id, Long familiaId);
}
