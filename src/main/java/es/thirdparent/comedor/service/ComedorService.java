package es.thirdparent.comedor.service;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.comedor.dto.ComidaDelDia;
import es.thirdparent.comedor.dto.MenuGuardado;
import es.thirdparent.comedor.dto.MenuLeido;
import es.thirdparent.comedor.dto.OpcionComedor;
import es.thirdparent.comedor.model.ComedorHijo;
import es.thirdparent.comedor.model.MenuComedor;
import es.thirdparent.comedor.model.MenuDia;
import es.thirdparent.comedor.repository.ComedorHijoRepository;
import es.thirdparent.comedor.repository.MenuComedorRepository;
import es.thirdparent.comedor.repository.MenuDiaRepository;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;

/**
 * Menús del comedor de una familia, el menú de cada hijo y lo que come cada uno cada día. Todo método recibe la
 * familia de la sesión y solo toca sus datos.
 */
@Service
public class ComedorService {

    /** Nombre del menú cuando el cole no le da ninguno, y el que se come por defecto si hay varios. */
    public static final String GENERAL = "General";

    private static final int NOMBRE_MAX = 60;

    private final MenuComedorRepository menus;
    private final MenuDiaRepository dias;
    private final ComedorHijoRepository elecciones;
    private final HijosService hijos;
    private final Clock reloj;

    public ComedorService(MenuComedorRepository menus, MenuDiaRepository dias, ComedorHijoRepository elecciones,
            HijosService hijos, Clock reloj) {
        this.menus = menus;
        this.dias = dias;
        this.elecciones = elecciones;
        this.hijos = hijos;
        this.reloj = reloj;
    }

    /**
     * Guarda un menú leído de un correo (design D2 y D3). Cada día sustituye al que hubiera en ese menú.
     *
     * @return lo guardado, o vacío si no traía ningún día con platos
     */
    @Transactional
    public Optional<MenuGuardado> guardar(Long familiaId, MenuLeido leido, Long correoId) {
        TreeMap<LocalDate, MenuLeido.Dia> porFecha = new TreeMap<>();
        for (MenuLeido.Dia d : leido.dias()) {
            if (d.fecha() != null && (plato(d.primero()) != null || plato(d.segundo()) != null
                    || plato(d.postre()) != null)) {
                porFecha.put(d.fecha(), d);
            }
        }
        if (porFecha.isEmpty()) {
            return Optional.empty();
        }
        MenuComedor menu = menuPara(familiaId, leido);
        for (MenuLeido.Dia d : porFecha.values()) {
            MenuDia dia = dias.findByMenuIdAndFecha(menu.getId(), d.fecha())
                    .orElseGet(() -> new MenuDia(menu.getId(), d.fecha()));
            dia.cambiar(plato(d.primero()), plato(d.segundo()), plato(d.postre()), correoId);
            dias.save(dia);
        }
        return Optional.of(new MenuGuardado(menu.getNombre(), leido.cambioPuntual(), porFecha.size(),
                porFecha.firstKey(), porFecha.lastKey()));
    }

    private MenuComedor menuPara(Long familiaId, MenuLeido leido) {
        String nombre = leido.nombre() == null || leido.nombre().isBlank() ? GENERAL : recortar(leido.nombre().strip(),
                NOMBRE_MAX);
        List<MenuComedor> deLaFamilia = menus.findByFamiliaIdOrderByNombreAsc(familiaId);
        Optional<MenuComedor> igual = deLaFamilia.stream()
                .filter(m -> normalizar(m.getNombre()).equals(normalizar(nombre))).findFirst();
        if (igual.isPresent()) {
            return igual.get();
        }
        if (leido.cambioPuntual() && deLaFamilia.size() == 1) {
            return deLaFamilia.getFirst();
        }
        return menus.save(new MenuComedor(familiaId, nombre, reloj.instant()));
    }

    /** Opciones del comedor en la ficha de un hijo. */
    @Transactional(readOnly = true)
    public List<OpcionComedor> opciones(Long familiaId) {
        List<OpcionComedor> opciones = new ArrayList<>();
        opciones.add(new OpcionComedor(OpcionComedor.AUTO, "El que mande el cole"));
        menus.findByFamiliaIdOrderByNombreAsc(familiaId).forEach(m -> opciones.add(
                new OpcionComedor(m.getId().toString(), "Menú «" + m.getNombre() + "»")));
        opciones.add(new OpcionComedor(OpcionComedor.NO, "No come en el cole"));
        return opciones;
    }

    /** La opción elegida para un hijo de la familia. */
    @Transactional(readOnly = true)
    public String opcion(Long familiaId, Long hijoId) {
        hijos.nombre(familiaId, hijoId); // que sea de la familia
        return elecciones.findById(hijoId).map(e -> !e.isComeEnCole() ? OpcionComedor.NO
                : e.getMenuId() == null ? OpcionComedor.AUTO : e.getMenuId().toString()).orElse(OpcionComedor.AUTO);
    }

    /** ¿Se puede elegir esta opción en esta familia? Vacío o nulo cuenta como «el que mande el cole». */
    @Transactional(readOnly = true)
    public boolean valida(Long familiaId, String valor) {
        try {
            menuElegido(familiaId, valor);
            return true;
        } catch (MenuDesconocidoException e) {
            return false;
        }
    }

    /**
     * Guarda la opción del comedor de un hijo de la familia.
     *
     * @throws MenuDesconocidoException si el menú no es de la familia
     */
    @Transactional
    public void elegir(Long familiaId, Long hijoId, String valor) {
        hijos.nombre(familiaId, hijoId); // que sea de la familia
        Long menuId = menuElegido(familiaId, valor);
        ComedorHijo eleccion = elecciones.findById(hijoId).orElseGet(() -> new ComedorHijo(hijoId));
        eleccion.elegir(!OpcionComedor.NO.equals(valor), menuId);
        elecciones.save(eleccion);
    }

    private Long menuElegido(Long familiaId, String valor) {
        if (valor == null || valor.isBlank() || OpcionComedor.AUTO.equals(valor) || OpcionComedor.NO.equals(valor)) {
            return null;
        }
        try {
            Long id = Long.valueOf(valor.strip());
            return menus.findByFamiliaIdOrderByNombreAsc(familiaId).stream().map(MenuComedor::getId)
                    .filter(id::equals).findFirst().orElseThrow(MenuDesconocidoException::new);
        } catch (NumberFormatException e) {
            throw new MenuDesconocidoException();
        }
    }

    /**
     * Lo que comen en el cole entre dos fechas, por día; los días sin menú para nadie no salen.
     *
     * @param hijoId hijo por el que filtrar, o {@code null} para todos
     */
    @Transactional(readOnly = true)
    public Map<LocalDate, ComidaDelDia> comidas(Long familiaId, LocalDate desde, LocalDate hasta, Long hijoId) {
        Map<HijoVista, Long> menuDe = menusDeCadaHijo(familiaId, hijoId);
        if (menuDe.isEmpty()) {
            return Map.of();
        }
        List<MenuDia> encontrados = dias.findByMenuIdInAndFechaBetweenOrderByFechaAsc(
                menuDe.values().stream().distinct().toList(), desde, hasta);
        return agrupar(familiaId, menuDe, encontrados);
    }


    private Map<LocalDate, ComidaDelDia> agrupar(Long familiaId, Map<HijoVista, Long> menuDe,
            List<MenuDia> encontrados) {
        Map<Long, String> nombres = menus.findByFamiliaIdOrderByNombreAsc(familiaId).stream()
                .collect(Collectors.toMap(MenuComedor::getId, MenuComedor::getNombre));
        Map<LocalDate, Map<Long, MenuDia>> porFecha = new TreeMap<>();
        encontrados.forEach(d -> porFecha.computeIfAbsent(d.getFecha(), f -> new HashMap<>()).put(d.getMenuId(), d));
        Map<LocalDate, ComidaDelDia> resultado = new LinkedHashMap<>();
        porFecha.forEach((fecha, delDia) -> {
            // Una línea por menú, en el orden de los hijos que lo comen.
            Map<Long, List<HijoVista>> quien = new LinkedHashMap<>();
            menuDe.forEach((hijo, menu) -> {
                if (delDia.containsKey(menu)) {
                    quien.computeIfAbsent(menu, m -> new ArrayList<>()).add(hijo);
                }
            });
            List<ComidaDelDia.Linea> lineas = quien.entrySet().stream().map(e -> {
                MenuDia d = delDia.get(e.getKey());
                return new ComidaDelDia.Linea(nombres.get(e.getKey()), List.copyOf(e.getValue()), d.getPrimero(),
                        d.getSegundo(), d.getPostre());
            }).toList();
            if (!lineas.isEmpty()) {
                resultado.put(fecha, new ComidaDelDia(fecha, lineas));
            }
        });
        return resultado;
    }

    /** El menú que come cada hijo que come en el cole (design D4), en el orden de los hijos. */
    private Map<HijoVista, Long> menusDeCadaHijo(Long familiaId, Long hijoId) {
        List<MenuComedor> deLaFamilia = menus.findByFamiliaIdOrderByNombreAsc(familiaId);
        if (deLaFamilia.isEmpty()) {
            return Map.of();
        }
        Long automatico = deLaFamilia.size() == 1 ? deLaFamilia.getFirst().getId()
                : deLaFamilia.stream().filter(m -> normalizar(m.getNombre()).equals(normalizar(GENERAL)))
                        .map(MenuComedor::getId).findFirst().orElse(null);
        List<HijoVista> vistas = hijos.vistas(familiaId).stream()
                .filter(h -> hijoId == null || h.id().equals(hijoId)).toList();
        Map<Long, ComedorHijo> eleccion = elecciones.findAllById(vistas.stream().map(HijoVista::id).toList())
                .stream().collect(Collectors.toMap(ComedorHijo::getHijoId, Function.identity()));
        List<Long> ids = deLaFamilia.stream().map(MenuComedor::getId).toList();
        Map<HijoVista, Long> menuDe = new LinkedHashMap<>();
        for (HijoVista h : vistas) {
            ComedorHijo e = eleccion.get(h.id());
            if (e != null && !e.isComeEnCole()) {
                continue;
            }
            Long menu = e != null && e.getMenuId() != null && ids.contains(e.getMenuId()) ? e.getMenuId() : automatico;
            if (menu != null) {
                menuDe.put(h, menu);
            }
        }
        return menuDe;
    }

    private static String plato(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return recortar(texto.strip(), MenuDia.PLATO_MAX);
    }

    private static String recortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }

    private static String normalizar(String texto) {
        String sinTildes = Normalizer.normalize(Objects.requireNonNullElse(texto, ""), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
    }
}
