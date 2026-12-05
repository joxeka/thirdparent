package es.thirdparent.agenda.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.thirdparent.agenda.model.Agenda;

public interface AgendaRepository extends JpaRepository<Agenda, Long> {

    @EntityGraph(attributePaths = "hijos")
    Optional<Agenda> findByIdAndFamiliaId(Long id, Long familiaId);

    /** Cosas sueltas del rango y series que lo solapan, con sus hijos en la misma consulta. */
    @Query("""
            select distinct a from Agenda a left join fetch a.hijos
            where a.familiaId = :familiaId
              and ((a.diasSemana is null and a.fecha between :desde and :hasta)
                or (a.diasSemana is not null and a.fecha <= :hasta and (a.fechaFin is null or a.fechaFin >= :desde)))
            """)
    List<Agenda> enRango(@Param("familiaId") Long familiaId, @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta);

    /** Cosas que no se repiten, de hoy en adelante: las que admiten pendientes ligados. */
    List<Agenda> findByFamiliaIdAndDiasSemanaIsNullAndFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(
            Long familiaId, LocalDate desde);

    /** Cosas cuyo único hijo es este: se borran con él. */
    @Query("""
            select a from Agenda a join a.hijos h
            where a.familiaId = :familiaId and h.id = :hijoId and size(a.hijos) = 1
            """)
    List<Agenda> soloDeHijo(@Param("familiaId") Long familiaId, @Param("hijoId") Long hijoId);

    /** Todo lo de la familia en lo que está este hijo, con todos sus hijos cargados. */
    @Query("""
            select distinct a from Agenda a join fetch a.hijos
            where a.familiaId = :familiaId and exists (select 1 from Agenda o join o.hijos h where o = a and h.id = :hijoId)
            """)
    List<Agenda> conHijo(@Param("familiaId") Long familiaId, @Param("hijoId") Long hijoId);
}
