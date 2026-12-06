package es.thirdparent.pendientes.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.thirdparent.pendientes.model.Pendiente;

public interface PendienteRepository extends JpaRepository<Pendiente, Long> {

    @EntityGraph(attributePaths = {"hijos", "materiales"})
    Optional<Pendiente> findByIdAndFamiliaId(Long id, Long familiaId);

    /** Pendientes sin hacer con sus hijos; el material se carga en lote (default_batch_fetch_size). */
    @EntityGraph(attributePaths = "hijos")
    List<Pendiente> findByFamiliaIdAndHechoFalseOrderByFechaLimiteAscIdAsc(Long familiaId);

    @EntityGraph(attributePaths = "hijos")
    List<Pendiente> findByFamiliaIdAndHechoTrueOrderByFechaLimiteDescIdDesc(Long familiaId);

    @EntityGraph(attributePaths = "hijos")
    List<Pendiente> findByFamiliaIdAndHechoTrueAndFechaLimiteBetweenOrderByFechaLimiteAscIdAsc(Long familiaId,
            LocalDate desde, LocalDate hasta);

    List<Pendiente> findByFamiliaIdAndHechoFalseAndFechaLimite(Long familiaId, LocalDate fechaLimite);

    List<Pendiente> findByFamiliaIdAndAgendaIdOrderByHechoAscFechaLimiteAscIdAsc(Long familiaId, Long agendaId);

    @Query("""
            select p from Pendiente p join p.hijos h
            where p.familiaId = :familiaId and h.id = :hijoId and size(p.hijos) = 1
            """)
    List<Pendiente> soloDeHijo(@Param("familiaId") Long familiaId, @Param("hijoId") Long hijoId);

    /** Todo lo de la familia en lo que está este hijo, con todos sus hijos cargados. */
    @Query("""
            select distinct p from Pendiente p join fetch p.hijos
            where p.familiaId = :familiaId and exists (select 1 from Pendiente o join o.hijos h where o = p and h.id = :hijoId)
            """)
    List<Pendiente> conHijo(@Param("familiaId") Long familiaId, @Param("hijoId") Long hijoId);
}
