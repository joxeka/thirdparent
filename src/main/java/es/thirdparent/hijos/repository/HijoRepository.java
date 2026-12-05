package es.thirdparent.hijos.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.thirdparent.hijos.model.Hijo;

public interface HijoRepository extends JpaRepository<Hijo, Long> {

    List<Hijo> findByFamiliaIdOrderByFechaNacimientoAscIdAsc(Long familiaId);

    Optional<Hijo> findByIdAndFamiliaId(Long id, Long familiaId);

    List<Hijo> findByFamiliaIdAndIdIn(Long familiaId, Collection<Long> ids);
}
