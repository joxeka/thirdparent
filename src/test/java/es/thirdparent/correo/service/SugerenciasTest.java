package es.thirdparent.correo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.correo.dto.CorreoVista;
import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.correo.model.EstadoCorreo;
import es.thirdparent.correo.model.Sugerencia;
import es.thirdparent.correo.repository.ConexionCorreoRepository;
import es.thirdparent.correo.repository.CorreoLeidoRepository;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.model.TipoPendiente;

/**
 * Spec correo-del-cole, «Apuntar lo que faltaba» y «Apuntar otra cosa del correo»: de la sugerencia guardada al
 * formulario relleno, y lo apuntado deja de ofrecerse. Spec acceso, «Apuntar desde un correo de otra familia».
 */
class SugerenciasTest {

    private static final Long FAMILIA = 1L;

    private final CorreoLeidoRepository correos = mock(CorreoLeidoRepository.class);
    private final CorreoService servicio = new CorreoService(mock(ConexionCorreoRepository.class), correos,
            mock(FuenteCorreo.class), mock(CifradoContrasenas.class), null,
            Clock.fixed(Instant.parse("2026-12-05T09:00:00Z"), RelojConfig.ZONA));
    private final CorreoLeido correo = new CorreoLeido(FAMILIA, "<f@cole.es>", "Función de Navidad",
            Instant.parse("2026-12-04T08:00:00Z"), null);

    @BeforeEach
    void preparar() {
        correo.procesado(EstadoCorreo.POR_REVISAR, List.of(), List.of("Falta la fecha límite de «Disfraz de pastor»."),
                List.of(new Sugerencia("pendiente", "Disfraz de pastor", "DISFRAZ", null, null, null, List.of(2L),
                        "Para la función", List.of("Túnica", "Cayado"), false),
                        new Sugerencia("agenda", "Ensayo general", "COLE", "2026-12-17", "10:00", null, List.of(),
                                null, List.of(), false)),
                Instant.parse("2026-12-04T09:00:00Z"));
        when(correos.findByIdAndFamiliaId(5L, FAMILIA)).thenReturn(Optional.of(correo));
        when(correos.findByIdAndFamiliaId(77L, FAMILIA)).thenReturn(Optional.empty());
        when(correos.findByFamiliaIdAndEstadoOrderByFechaDescIdDesc(FAMILIA, EstadoCorreo.POR_REVISAR))
                .thenReturn(List.of(correo));
    }

    /** Spec correo-del-cole, «Apuntar lo que faltaba». */
    @Test
    void elPendienteSaleRellenoYDejaDeOfrecerseAlApuntarlo() {
        PendienteForm f = servicio.formularioPendiente(FAMILIA, 5L, 0);
        assertThat(f.getTitulo()).isEqualTo("Disfraz de pastor");
        assertThat(f.getTipo()).isEqualTo(TipoPendiente.DISFRAZ);
        assertThat(f.getFechaLimite()).isNull();
        assertThat(f.getHijos()).containsExactly(2L);
        assertThat(f.getNotas()).isEqualTo("Para la función");
        assertThat(f.getMaterial()).isEqualTo("Túnica\nCayado");

        AgendaForm ensayo = servicio.formularioAgenda(FAMILIA, 5L, 1);
        assertThat(ensayo.getFecha()).isEqualTo(LocalDate.of(2026, 12, 17));
        assertThat(ensayo.getHoraInicio()).hasToString("10:00");

        servicio.apuntadoDesdeRevision(FAMILIA, 5L, 0, "Disfraz de pastor (antes del 18 de diciembre)");

        CorreoVista vista = servicio.porRevisar(FAMILIA).getFirst();
        assertThat(vista.sugerencias()).extracting(CorreoVista.SugerenciaVista::titulo)
                .containsExactly("Ensayo general");
        assertThat(vista.creado()).containsExactly("Disfraz de pastor (antes del 18 de diciembre)");
        assertThat(vista.porRevisar()).isTrue();
        // Ya apuntada, ese formulario sale como el de «otra cosa»: con el asunto.
        assertThat(servicio.formularioPendiente(FAMILIA, 5L, 0).getTitulo()).isEqualTo("Función de Navidad");
    }

    /** Spec correo-del-cole, «Apuntar otra cosa del correo». */
    @Test
    void otraCosaSaleConElAsuntoComoTitulo() {
        AgendaForm f = servicio.formularioAgenda(FAMILIA, 5L, null);
        assertThat(f.getTitulo()).isEqualTo("Función de Navidad");
        assertThat(f.getTipo()).isEqualTo(TipoAgenda.COLE);
        // Una posición de otra clase tampoco rellena nada de la sugerencia.
        assertThat(servicio.formularioAgenda(FAMILIA, 5L, 0).getTitulo()).isEqualTo("Función de Navidad");
    }

    /** Al darlo por revisado, las sugerencias se borran. */
    @Test
    void alDarloPorRevisadoSeOlvidanLasSugerencias() {
        servicio.darPorRevisado(FAMILIA, 5L);
        assertThat(correo.listaSugerencias()).isEmpty();
    }

    /** Spec acceso, «Apuntar desde un correo de otra familia». */
    @Test
    void unCorreoDeOtraFamiliaNoExiste() {
        assertThatThrownBy(() -> servicio.formularioAgenda(FAMILIA, 77L, null))
                .isInstanceOf(NoEncontradoException.class);
        assertThatThrownBy(() -> servicio.apuntadoDesdeRevision(FAMILIA, 77L, 0, "x"))
                .isInstanceOf(NoEncontradoException.class);
    }
}
