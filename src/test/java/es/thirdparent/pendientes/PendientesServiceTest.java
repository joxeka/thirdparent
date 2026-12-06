package es.thirdparent.pendientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import es.thirdparent.agenda.dto.CosaLigable;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.hijos.repository.HijoRepository;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.model.Pendiente;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.repository.PendienteRepository;
import es.thirdparent.pendientes.service.FechaLimitePosteriorException;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec pendientes, «Fecha límite posterior», «Pendiente vencido», «Material del trabajo» y «Disfraz para la actuación»,
 * sin base de datos.
 */
class PendientesServiceTest {

    private static final Long FAMILIA = 1L;
    private final PendienteRepository repo = mock(PendienteRepository.class);
    private final AgendaService agenda = mock(AgendaService.class);
    private final PendientesService servicio = new PendientesService(repo, mock(HijoRepository.class), agenda,
            Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneId.of("Europe/Madrid")));

    private static PendienteForm form(String titulo, LocalDate limite) {
        PendienteForm f = new PendienteForm();
        f.setTitulo(titulo);
        f.setTipo(TipoPendiente.DISFRAZ);
        f.setFechaLimite(limite);
        return f;
    }

    /** Spec pendientes, «Fecha límite posterior». */
    @Test
    void noSeGuardaConFechaLimitePosteriorALaDeSuCosa() {
        when(agenda.ligable(FAMILIA, 7L)).thenReturn(Optional.of(new CosaLigable(7L, "Actuación de Navidad", LocalDate.of(2026, 12, 18))));
        PendienteForm f = form("Comprar disfraz de pastor", LocalDate.of(2026, 12, 19));
        f.setAgendaId(7L);

        assertThatThrownBy(() -> servicio.crear(FAMILIA, f)).isInstanceOf(FechaLimitePosteriorException.class);
        verify(repo, never()).save(any());
    }

    /** Spec pendientes, «Pendiente vencido»; «Material del trabajo». */
    @Test
    void unPendienteSinHacerDeAyerSigueALaVistaComoVencido() {
        Pendiente trabajo = new Pendiente(FAMILIA, Instant.EPOCH);
        trabajo.actualizar("Trabajo de ciencias", TipoPendiente.TRABAJO, LocalDate.of(2026, 12, 13), null, null, Set.of(),
                List.of("Cartulina", "Pegamento", "Rotuladores"));
        trabajo.alternarMaterial(0);
        trabajo.alternarMaterial(1);
        when(repo.findByFamiliaIdAndHechoFalseOrderByFechaLimiteAscIdAsc(FAMILIA)).thenReturn(List.of(trabajo));
        when(agenda.ligadas(eq(FAMILIA), anyCollection())).thenReturn(Map.of());

        PendienteVista vista = servicio.sinHacer(FAMILIA).getFirst();

        assertThat(vista.vencido()).isTrue();
        assertThat(vista.comprados()).isEqualTo(2);
        assertThat(vista.materiales()).hasSize(3);
    }

    /** Spec pendientes, «Disfraz para la actuación»: muestra para qué cosa de la agenda es y de qué día. */
    @Test
    void unPendienteLigadoSabeElTituloYLaFechaDeSuCosa() {
        Pendiente disfraz = new Pendiente(FAMILIA, Instant.EPOCH);
        disfraz.actualizar("Comprar disfraz de pastor", TipoPendiente.DISFRAZ, LocalDate.of(2026, 12, 18), null, 7L,
                Set.of(), List.of());
        when(repo.findByFamiliaIdAndHechoFalseOrderByFechaLimiteAscIdAsc(FAMILIA)).thenReturn(List.of(disfraz));
        when(agenda.ligadas(FAMILIA, List.of(7L))).thenReturn(
                Map.of(7L, new CosaLigable(7L, "Actuación de Navidad", LocalDate.of(2026, 12, 18))));

        PendienteVista vista = servicio.sinHacer(FAMILIA).getFirst();

        assertThat(vista.agendaTitulo()).isEqualTo("Actuación de Navidad");
        assertThat(vista.agendaFecha()).isEqualTo(LocalDate.of(2026, 12, 18));
        assertThat(vista.plazo(LocalDate.of(2026, 12, 17))).isEqualTo("Vence mañana");
        assertThat(vista.plazo(LocalDate.of(2026, 12, 20))).isEqualTo("Vencido hace 2 días");
    }
}
