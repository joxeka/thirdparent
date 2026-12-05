package es.thirdparent.familia;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.familia.dto.AgendaPorDias;
import es.thirdparent.familia.dto.AgendaPorDias.Que;
import es.thirdparent.familia.dto.AgendaPorDias.Tramo;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.model.TipoPendiente;

/** Spec agenda, «Lo que pasa y lo que hay que preparar», «Sin preparar a tiempo», «Diez días cada vez» y «Más allá de la semana que viene»: cómo se agrupan los días. */
class AgendaPorDiasTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14); // lunes

    private static Ocurrencia cosa(long id, LocalDate fecha) {
        return new Ocurrencia(id, "Cosa " + id, TipoAgenda.COLE, fecha, null, null, false, false, List.of());
    }

    private static PendienteVista pendiente(long id, LocalDate fecha, Long agendaId) {
        return new PendienteVista(id, "Pendiente " + id, TipoPendiente.OTRO, fecha, false, false, fecha.isBefore(HOY),
                List.of(), List.of(), null, agendaId);
    }

    @Test
    void desdeHoyLoVencidoVaPrimeroYLuegoPorSemanas() {
        List<PendienteVista> tareas = List.of(pendiente(1, HOY.minusDays(2), 9L), pendiente(2, HOY, null),
                pendiente(3, HOY.plusDays(8), null), pendiente(4, HOY.plusDays(20), null));
        AgendaPorDias a = AgendaPorDias.componer(HOY, HOY, 10, Que.TODO,
                List.of(cosa(9, HOY.plusDays(1)), cosa(10, HOY.plusDays(9))), tareas, tareas, List.of());

        assertThat(a.tramos()).extracting(Tramo::clave).containsExactly("vencidos", "hoy", "semana", "siguiente");
        assertThat(a.tramos().get(2).dias().get(0).eventos().get(0).preparar()).isEqualTo(1);
        assertThat(a.tramos().get(2).dias().get(0).eventos().get(0).sinPreparar()).isTrue();
        assertThat(a.tramos().get(3).dias()).hasSize(2);
        assertThat(a.tramos().get(3).detalle()).isEqualTo("del 21 al 27 de diciembre");
        assertThat(a.hasta()).isEqualTo(HOY.plusDays(9));
        assertThat(a.masAdelante()).isEqualTo(1);
    }

    @Test
    void otrosDiasSinVencidosYPorSemanaDeCalendario() {
        LocalDate desde = LocalDate.of(2027, 1, 3); // domingo
        AgendaPorDias a = AgendaPorDias.componer(HOY, desde, 10, Que.TODO,
                List.of(cosa(1, desde), cosa(2, desde.plusDays(1))), List.of(pendiente(3, HOY.minusDays(1), null)),
                List.of(), List.of());

        assertThat(a.tramos()).extracting(Tramo::titulo)
                .containsExactly("Semana del 28 de diciembre al 3 de enero", "Semana del 4 al 10 de enero");
    }

    @Test
    void soloUnCarril() {
        AgendaPorDias a = AgendaPorDias.componer(HOY, HOY, 10, Que.PASA, List.of(cosa(1, HOY)),
                List.of(pendiente(2, HOY, null)), List.of(), List.of());

        assertThat(a.tramos().get(0).dias().get(0).tareas()).isEmpty();
        assertThat(a.tramos().get(0).total()).isEqualTo(1);
        assertThat(Que.de("raro")).isEqualTo(Que.TODO);
    }
}
