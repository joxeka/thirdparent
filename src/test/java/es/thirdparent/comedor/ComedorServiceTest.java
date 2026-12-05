package es.thirdparent.comedor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.thirdparent.comedor.dto.ComidaDelDia;
import es.thirdparent.comedor.dto.MenuGuardado;
import es.thirdparent.comedor.dto.MenuLeido;
import es.thirdparent.comedor.model.ComedorHijo;
import es.thirdparent.comedor.model.MenuComedor;
import es.thirdparent.comedor.model.MenuDia;
import es.thirdparent.comedor.repository.ComedorHijoRepository;
import es.thirdparent.comedor.repository.MenuComedorRepository;
import es.thirdparent.comedor.repository.MenuDiaRepository;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.comedor.service.MenuDesconocidoException;
import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;

/**
 * Spec comedor, «Menú del mes», «Volver a leer el correo del menú», «Cambia un día», «Un solo menú», «Menús
 * distintos» y «No come en el cole»: el servicio con los repositorios sustituidos por dobles que guardan en memoria.
 */
class ComedorServiceTest {

    private static final Long FAMILIA = 1L;
    private static final HijoVista BLANCA = new HijoVista(1L, "Blanca", "coral");
    private static final HijoVista ANTONIO = new HijoVista(2L, "Antonio", "azul");
    private static final LocalDate DIA_9 = LocalDate.of(2026, 12, 9);
    private static final LocalDate DIA_10 = LocalDate.of(2026, 12, 10);

    private final MenuComedorRepository menus = mock(MenuComedorRepository.class);
    private final MenuDiaRepository dias = mock(MenuDiaRepository.class);
    private final ComedorHijoRepository elecciones = mock(ComedorHijoRepository.class);
    private final HijosService hijos = mock(HijosService.class);
    private final ComedorService servicio = new ComedorService(menus, dias, elecciones, hijos,
            Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), RelojConfig.ZONA));

    private final List<MenuComedor> guardados = new ArrayList<>();
    private final List<MenuDia> diasGuardados = new ArrayList<>();
    private final Map<Long, ComedorHijo> eleccionesGuardadas = new HashMap<>();

    @BeforeEach
    void preparar() {
        when(hijos.vistas(FAMILIA)).thenReturn(List.of(BLANCA, ANTONIO));
        when(menus.findByFamiliaIdOrderByNombreAsc(FAMILIA)).thenAnswer(i -> List.copyOf(guardados));
        when(menus.save(any())).thenAnswer(i -> {
            MenuComedor m = i.getArgument(0);
            id(m, guardados.size() + 10L);
            guardados.add(m);
            return m;
        });
        when(dias.findByMenuIdAndFecha(anyLong(), any())).thenAnswer(i -> diasGuardados.stream()
                .filter(d -> d.getMenuId().equals(i.getArgument(0)) && d.getFecha().equals(i.getArgument(1)))
                .findFirst());
        when(dias.save(any())).thenAnswer(i -> {
            MenuDia d = i.getArgument(0);
            if (!diasGuardados.contains(d)) {
                diasGuardados.add(d);
            }
            return d;
        });
        when(dias.findByMenuIdInAndFechaBetweenOrderByFechaAsc(anyCollection(), any(), any())).thenAnswer(i -> {
            List<Long> ids = List.copyOf(i.getArgument(0));
            LocalDate desde = i.getArgument(1);
            LocalDate hasta = i.getArgument(2);
            return diasGuardados.stream().filter(d -> ids.contains(d.getMenuId()))
                    .filter(d -> !d.getFecha().isBefore(desde) && !d.getFecha().isAfter(hasta))
                    .sorted((a, b) -> a.getFecha().compareTo(b.getFecha())).toList();
        });
        when(elecciones.findById(anyLong())).thenAnswer(i -> Optional.ofNullable(eleccionesGuardadas.get(
                (Long) i.getArgument(0))));
        when(elecciones.findAllById(any())).thenAnswer(i -> List.copyOf(eleccionesGuardadas.values()));
        when(elecciones.save(any())).thenAnswer(i -> {
            ComedorHijo e = i.getArgument(0);
            eleccionesGuardadas.put(e.getHijoId(), e);
            return e;
        });
    }

    private static void id(Object entidad, Long id) {
        try {
            Field f = entidad.getClass().getDeclaredField("id");
            f.setAccessible(true);
            f.set(entidad, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static MenuLeido diciembre(String nombre, int cuantos) {
        List<MenuLeido.Dia> lista = new ArrayList<>();
        LocalDate d = LocalDate.of(2026, 12, 1);
        while (lista.size() < cuantos) {
            if (d.getDayOfWeek().getValue() <= 5) {
                lista.add(new MenuLeido.Dia(d, d.equals(DIA_10) ? "Lentejas" : "Macarrones", "Merluza", "Fruta"));
            }
            d = d.plusDays(1);
        }
        return new MenuLeido(nombre, false, lista);
    }

    /** Spec comedor, «Menú del mes». */
    @Test
    void elMenuDelMesSeGuardaComoGeneral() {
        Optional<MenuGuardado> guardado = servicio.guardar(FAMILIA, diciembre(null, 15), 9L);

        assertThat(guardado).get().satisfies(g -> {
            assertThat(g.nombre()).isEqualTo("General");
            assertThat(g.dias()).isEqualTo(15);
            assertThat(g.desde()).isEqualTo(LocalDate.of(2026, 12, 1));
        });
        assertThat(guardados).extracting(MenuComedor::getNombre).containsExactly("General");
        assertThat(diasGuardados).hasSize(15);
    }

    /** Spec comedor, «Volver a leer el correo del menú». */
    @Test
    void volverALeerNoDuplicaDias() {
        servicio.guardar(FAMILIA, diciembre(null, 15), 9L);
        servicio.guardar(FAMILIA, diciembre(null, 15), 9L);

        assertThat(guardados).hasSize(1);
        assertThat(diasGuardados).hasSize(15);
    }

    @Test
    void unMenuSinPlatosNoGuardaNada() {
        assertThat(servicio.guardar(FAMILIA, new MenuLeido(null, false,
                List.of(new MenuLeido.Dia(DIA_9, " ", null, null))), 9L)).isEmpty();
        verify(menus, never()).save(any());
    }

    /** Spec comedor, «Cambia un día»: el cambio sin nombre conocido va al único menú y solo toca su día. */
    @Test
    void unCambioPuntualSustituyeSoloSuDia() {
        servicio.guardar(FAMILIA, diciembre(null, 15), 9L);

        Optional<MenuGuardado> cambio = servicio.guardar(FAMILIA, new MenuLeido("Menú diciembre", true,
                List.of(new MenuLeido.Dia(DIA_10, "Crema de calabaza", "Merluza", "Fruta"))), 12L);

        assertThat(cambio).get().extracting(MenuGuardado::nombre, MenuGuardado::dias).containsExactly("General", 1);
        assertThat(guardados).hasSize(1);
        assertThat(diasGuardados).hasSize(15);
        assertThat(diasGuardados).filteredOn(d -> d.getFecha().equals(DIA_10)).singleElement()
                .extracting(MenuDia::getPrimero).isEqualTo("Crema de calabaza");
        assertThat(diasGuardados).filteredOn(d -> d.getFecha().equals(DIA_9)).singleElement()
                .extracting(MenuDia::getPrimero).isEqualTo("Macarrones");
    }

    /** Spec comedor, «Un solo menú» y «Comen lo mismo» (los datos): una sola línea para los dos. */
    @Test
    void conUnSoloMenuLosDosLoComenEnUnaLinea() {
        servicio.guardar(FAMILIA, diciembre(null, 15), 9L);

        Map<LocalDate, ComidaDelDia> comidas = servicio.comidas(FAMILIA, DIA_9, DIA_9, null);

        assertThat(comidas.get(DIA_9).lineas()).singleElement().satisfies(l -> {
            assertThat(l.hijos()).containsExactly(BLANCA, ANTONIO);
            assertThat(l.platos()).containsExactly("Macarrones", "Merluza", "Fruta");
        });
    }

    /** Spec comedor, «Menús distintos» y «Filtrado por hijo» (los datos). */
    @Test
    void cadaHijoConSuMenu() {
        servicio.guardar(FAMILIA, diciembre(null, 15), 9L);
        servicio.guardar(FAMILIA, new MenuLeido("Sólido", false,
                List.of(new MenuLeido.Dia(DIA_9, "Puré de verduras", "Pescado", "Yogur"))), 10L);
        Long solido = guardados.stream().filter(m -> m.getNombre().equals("Sólido")).findFirst().orElseThrow()
                .getId();
        when(hijos.nombre(FAMILIA, ANTONIO.id())).thenReturn("Antonio");

        servicio.elegir(FAMILIA, ANTONIO.id(), solido.toString());

        ComidaDelDia dia = servicio.comidas(FAMILIA, DIA_9, DIA_9, null).get(DIA_9);
        assertThat(dia.variosMenus()).isTrue();
        assertThat(dia.lineas()).extracting(ComidaDelDia.Linea::menu).containsExactly("General", "Sólido");
        assertThat(dia.lineas().get(0).hijos()).containsExactly(BLANCA);
        assertThat(dia.lineas().get(1).hijos()).containsExactly(ANTONIO);
        assertThat(servicio.comidas(FAMILIA, DIA_9, DIA_9, BLANCA.id()).get(DIA_9).lineas()).singleElement()
                .extracting(ComidaDelDia.Linea::menu).isEqualTo("General");
    }

    /** Spec comedor, «No come en el cole». */
    @Test
    void quienNoComeEnElColeNoSale() {
        servicio.guardar(FAMILIA, diciembre(null, 15), 9L);
        when(hijos.nombre(FAMILIA, BLANCA.id())).thenReturn("Blanca");

        servicio.elegir(FAMILIA, BLANCA.id(), "no");

        assertThat(servicio.opcion(FAMILIA, BLANCA.id())).isEqualTo("no");
        assertThat(servicio.comidas(FAMILIA, DIA_9, DIA_9, null).get(DIA_9).lineas()).singleElement()
                .satisfies(l -> assertThat(l.hijos()).containsExactly(ANTONIO));
        assertThat(servicio.comidas(FAMILIA, DIA_9, DIA_9, BLANCA.id())).isEmpty();
    }

    /** Spec comedor, «Menú de cada hijo»: un menú de otra familia no se acepta. */
    @Test
    void unMenuAjenoNoSeAcepta() {
        when(hijos.nombre(FAMILIA, BLANCA.id())).thenReturn("Blanca");

        assertThat(servicio.valida(FAMILIA, "99")).isFalse();
        assertThat(servicio.valida(FAMILIA, "auto")).isTrue();
        assertThatThrownBy(() -> servicio.elegir(FAMILIA, BLANCA.id(), "99"))
                .isInstanceOf(MenuDesconocidoException.class);
        verify(elecciones, never()).save(any());
    }

    @Test
    void unHijoAjenoNoSeToca() {
        when(hijos.nombre(eq(FAMILIA), eq(77L))).thenThrow(new NoEncontradoException());

        assertThatThrownBy(() -> servicio.elegir(FAMILIA, 77L, "no")).isInstanceOf(NoEncontradoException.class);
        verify(elecciones, times(0)).save(any());
    }

}
