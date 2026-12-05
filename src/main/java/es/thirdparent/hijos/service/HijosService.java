package es.thirdparent.hijos.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.hijos.dto.HijoFicha;
import es.thirdparent.hijos.dto.HijoForm;
import es.thirdparent.hijos.dto.HijoPistas;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.model.ColorHijo;
import es.thirdparent.hijos.model.Hijo;
import es.thirdparent.hijos.repository.HijoRepository;

/** Hijos de una familia. Todo método recibe la familia de la sesión y solo toca sus datos. */
@Service
public class HijosService {

    private final HijoRepository hijos;
    private final Clock reloj;

    public HijosService(HijoRepository hijos, Clock reloj) {
        this.hijos = hijos;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<HijoFicha> listar(Long familiaId) {
        LocalDate hoy = LocalDate.now(reloj);
        return hijos.findByFamiliaIdOrderByFechaNacimientoAscIdAsc(familiaId).stream()
                .map(h -> new HijoFicha(h.getId(), h.getNombre(), h.getFechaNacimiento(), h.getColor(),
                        edad(h.getFechaNacimiento(), hoy)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HijoVista> vistas(Long familiaId) {
        return hijos.findByFamiliaIdOrderByFechaNacimientoAscIdAsc(familiaId).stream().map(HijoVista::de).toList();
    }

    @Transactional(readOnly = true)
    public HijoForm formulario(Long familiaId, Long hijoId) {
        Hijo h = buscar(familiaId, hijoId);
        HijoForm form = new HijoForm();
        form.setNombre(h.getNombre());
        form.setFechaNacimiento(h.getFechaNacimiento());
        form.setColor(h.getColor());
        form.setCurso(h.getCurso());
        form.setTutor(h.getTutor());
        form.setActividades(h.getActividades());
        form.setOtraPista(h.getOtraPista());
        return form;
    }

    @Transactional(readOnly = true)
    public String nombre(Long familiaId, Long hijoId) {
        return buscar(familiaId, hijoId).getNombre();
    }

    /**
     * Colores que se pueden elegir: los que no tiene ningún hermano. Si los seis están en uso, todos.
     *
     * @param hijoId el hijo que se edita, o {@code null} en un alta
     */
    @Transactional(readOnly = true)
    public Set<ColorHijo> coloresLibres(Long familiaId, Long hijoId) {
        Set<ColorHijo> ocupados = hijos.findByFamiliaIdOrderByFechaNacimientoAscIdAsc(familiaId).stream()
                .filter(h -> !h.getId().equals(hijoId))
                .map(Hijo::getColor)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(ColorHijo.class)));
        if (ocupados.size() == ColorHijo.values().length) {
            return EnumSet.allOf(ColorHijo.class);
        }
        EnumSet<ColorHijo> libres = EnumSet.allOf(ColorHijo.class);
        libres.removeAll(ocupados);
        return libres;
    }

    /** Primer color libre, para proponerlo en el alta. */
    @Transactional(readOnly = true)
    public ColorHijo colorPropuesto(Long familiaId) {
        return coloresLibres(familiaId, null).iterator().next();
    }

    @Transactional
    public Long crear(Long familiaId, HijoForm form) {
        comprobarColor(familiaId, null, form.getColor());
        Hijo hijo = new Hijo(familiaId, form.getNombre(), form.getFechaNacimiento(), form.getColor(), reloj.instant());
        hijo.cambiarPistas(form.getCurso(), form.getTutor(), form.getActividades(), form.getOtraPista());
        return hijos.save(hijo).getId();
    }

    @Transactional
    public void actualizar(Long familiaId, Long hijoId, HijoForm form) {
        Hijo hijo = buscar(familiaId, hijoId);
        comprobarColor(familiaId, hijoId, form.getColor());
        hijo.actualizar(form.getNombre(), form.getFechaNacimiento(), form.getColor());
        hijo.cambiarPistas(form.getCurso(), form.getTutor(), form.getActividades(), form.getOtraPista());
    }

    /** Los hijos con sus pistas, para reconocer de quién es un correo. */
    @Transactional(readOnly = true)
    public List<HijoPistas> pistas(Long familiaId) {
        return hijos.findByFamiliaIdOrderByFechaNacimientoAscIdAsc(familiaId).stream().map(HijoPistas::de).toList();
    }

    Hijo buscar(Long familiaId, Long hijoId) {
        return hijos.findByIdAndFamiliaId(hijoId, familiaId).orElseThrow(NoEncontradoException::new);
    }

    private void comprobarColor(Long familiaId, Long hijoId, ColorHijo color) {
        if (!coloresLibres(familiaId, hijoId).contains(color)) {
            throw new ColorOcupadoException();
        }
    }

    /** Edad en meses por debajo de los dos años y en años desde ahí. */
    public static String edad(LocalDate nacimiento, LocalDate hoy) {
        Period p = Period.between(nacimiento, hoy);
        if (p.getYears() < 2) {
            long meses = p.toTotalMonths();
            return meses == 1 ? "1 mes" : meses + " meses";
        }
        return p.getYears() + " años";
    }
}
