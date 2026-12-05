package es.thirdparent.familia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.familia.dto.Importante;
import es.thirdparent.familia.service.PanelFamiliaService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec panel-familia, «Importante resuelto» y «Solo Lucía»: lo importante del inicio con la agenda y los pendientes ya
 * calculados. Hoy es el lunes 14 de diciembre de 2026.
 */
class PanelFamiliaServiceTest {

    private static final Long FAMILIA = 1L;
    private static final LocalDate LUNES = LocalDate.of(2026, 12, 14);
    private static final HijoVista LUCIA = new HijoVista(1L, "Lucía", "coral");
    private static final HijoVista MARIO = new HijoVista(2L, "Mario", "azul");

    private final AgendaService agenda = mock(AgendaService.class);
    private final PendientesService pendientes = mock(PendientesService.class);
    private final PanelFamiliaService servicio = new PanelFamiliaService(agenda, pendientes,
            Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneId.of("Europe/Madrid")));

    private static Ocurrencia natacion(LocalDate dia) {
        return new Ocurrencia(10L, "Natación", TipoAgenda.EXTRAESCOLAR, dia, LocalTime.of(17, 30), null, true, true,
                List.of(MARIO));
    }

    private static final Ocurrencia ULTIMO_DIA = new Ocurrencia(11L, "Último día de cole", TipoAgenda.COLE,
            LUNES.plusDays(4), null, null, true, false, List.of());
    private static final Ocurrencia DENTISTA = new Ocurrencia(12L, "Dentista", TipoAgenda.MEDICO, LUNES.plusDays(2),
            LocalTime.of(10, 0), null, false, false, List.of(LUCIA));
    private static final PendienteVista DISFRAZ = new PendienteVista(20L, "Comprar disfraz de pastor",
            TipoPendiente.DISFRAZ, LUNES.plusDays(3), false, true, false, List.of(LUCIA), List.of(), null);

    @BeforeEach
    void datos() {
        when(agenda.ocurrencias(eq(FAMILIA), eq(LUNES), any())).thenReturn(
                List.of(natacion(LUNES), DENTISTA, ULTIMO_DIA, natacion(LUNES.plusDays(7))));
        when(pendientes.sinHacer(FAMILIA)).thenReturn(List.of(DISFRAZ));
    }

    /** Cada serie, solo su próxima vez; lo no importante no sale; todo por fecha. */
    @Test
    void loImportanteDeHoyEnAdelantePorFecha() {
        assertThat(servicio.importantes(FAMILIA, null)).extracting(Importante::titulo)
                .containsExactly("Natación", "Comprar disfraz de pastor", "Último día de cole");
    }

    /** Spec panel-familia, «Importante resuelto». */
    @Test
    void unPendienteImportanteHechoDejaDeSalir() {
        when(pendientes.sinHacer(FAMILIA)).thenReturn(List.of());

        assertThat(servicio.importantes(FAMILIA, null)).extracting(Importante::titulo)
                .doesNotContain("Comprar disfraz de pastor");
    }

    /** Spec panel-familia, «Solo Lucía». */
    @Test
    void alFiltrarPorLuciaSeVeLoDeLaFamiliaYNoLoDeMario() {
        assertThat(servicio.importantes(FAMILIA, LUCIA.id())).extracting(Importante::titulo)
                .containsExactly("Comprar disfraz de pastor", "Último día de cole");
    }
}
