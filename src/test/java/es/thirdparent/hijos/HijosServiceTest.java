package es.thirdparent.hijos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import es.thirdparent.hijos.dto.HijoForm;
import es.thirdparent.hijos.model.ColorHijo;
import es.thirdparent.hijos.model.Hijo;
import es.thirdparent.hijos.repository.HijoRepository;
import es.thirdparent.hijos.service.ColorOcupadoException;
import es.thirdparent.hijos.service.HijosService;

/** Spec hijos, «Color de un hermano» y «Bebé»: reglas del color y de la edad, sin base de datos. */
class HijosServiceTest {

    private static final Long FAMILIA = 1L;
    private final HijoRepository repo = mock(HijoRepository.class);
    private final HijosService servicio = new HijosService(repo,
            Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneId.of("Europe/Madrid")));

    private static Hijo hijo(long id, String nombre, ColorHijo color) {
        Hijo h = new Hijo(FAMILIA, nombre, LocalDate.of(2017, 5, 10), color, Instant.EPOCH);
        ReflectionTestUtils.setField(h, "id", id);
        return h;
    }

    /** Spec hijos, «Color de un hermano». */
    @Test
    void elColorDeUnHermanoNoSeOfreceNiSeAcepta() {
        when(repo.findByFamiliaIdOrderByFechaNacimientoAscIdAsc(FAMILIA)).thenReturn(List.of(hijo(1, "Mario", ColorHijo.AZUL)));

        assertThat(servicio.coloresLibres(FAMILIA, null)).doesNotContain(ColorHijo.AZUL).hasSize(5);
        HijoForm lucia = new HijoForm();
        lucia.setNombre("Lucía");
        lucia.setFechaNacimiento(LocalDate.of(2020, 3, 3));
        lucia.setColor(ColorHijo.AZUL);
        assertThatThrownBy(() -> servicio.crear(FAMILIA, lucia)).isInstanceOf(ColorOcupadoException.class);
    }

    @Test
    void alEditarSuPropioColorSigueLibre() {
        when(repo.findByFamiliaIdOrderByFechaNacimientoAscIdAsc(FAMILIA)).thenReturn(List.of(hijo(1, "Mario", ColorHijo.AZUL)));

        assertThat(servicio.coloresLibres(FAMILIA, 1L)).contains(ColorHijo.AZUL);
    }

    @Test
    void conLosSeisColoresEnUsoSeOfrecenTodos() {
        List<Hijo> seis = Arrays.stream(ColorHijo.values()).map(c -> hijo(c.ordinal() + 1, "H" + c, c)).toList();
        when(repo.findByFamiliaIdOrderByFechaNacimientoAscIdAsc(FAMILIA)).thenReturn(seis);

        assertThat(servicio.coloresLibres(FAMILIA, null)).containsExactlyInAnyOrder(ColorHijo.values());
    }

    /** Spec hijos, «Bebé». */
    @Test
    void edadEnMesesPorDebajoDeDosAnosYEnAnosDesdeAhi() {
        LocalDate hoy = LocalDate.of(2026, 12, 14);
        assertThat(HijosService.edad(hoy.minusMonths(14), hoy)).isEqualTo("14 meses");
        assertThat(HijosService.edad(hoy.minusMonths(1), hoy)).isEqualTo("1 mes");
        assertThat(HijosService.edad(hoy.minusYears(2), hoy)).isEqualTo("2 años");
        assertThat(HijosService.edad(LocalDate.of(2020, 3, 3), hoy)).isEqualTo("6 años");
    }
}
