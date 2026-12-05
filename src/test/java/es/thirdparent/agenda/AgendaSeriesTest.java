package es.thirdparent.agenda;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import org.junit.jupiter.api.Test;

import es.thirdparent.agenda.model.Agenda;
import es.thirdparent.agenda.model.TipoAgenda;

/** Spec agenda, «Natación dos días»: cálculo de las series semanales, sin base de datos. */
class AgendaSeriesTest {

    /** Spec agenda, «Natación dos días». */
    @Test
    void natacionApareceMartesYJuevesHastaSuFechaDeFin() {
        Agenda natacion = new Agenda(1L, Instant.EPOCH);
        natacion.actualizar("Natación", TipoAgenda.EXTRAESCOLAR, LocalDate.of(2026, 12, 1), LocalTime.of(17, 30), null,
                null, Set.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), LocalDate.of(2026, 12, 18), Set.of());

        assertThat(natacion.ocurreEl(LocalDate.of(2026, 12, 15))).isTrue();
        assertThat(natacion.ocurreEl(LocalDate.of(2026, 12, 17))).isTrue();
        assertThat(natacion.ocurreEl(LocalDate.of(2026, 12, 14))).isFalse();
        assertThat(natacion.ocurreEl(LocalDate.of(2026, 12, 16))).isFalse();
        assertThat(natacion.ocurreEl(LocalDate.of(2026, 12, 22))).isFalse();
        assertThat(natacion.ocurreEl(LocalDate.of(2026, 11, 26))).isFalse();
    }

    @Test
    void unaCosaSinRepeticionSoloApareceSuDia() {
        Agenda cita = new Agenda(1L, Instant.EPOCH);
        cita.actualizar("Pediatra", TipoAgenda.MEDICO, LocalDate.of(2026, 12, 14), LocalTime.of(17, 0), null, null,
                Set.of(), null, Set.of());

        assertThat(cita.seRepite()).isFalse();
        assertThat(cita.ocurreEl(LocalDate.of(2026, 12, 14))).isTrue();
        assertThat(cita.ocurreEl(LocalDate.of(2026, 12, 21))).isFalse();
    }
}
