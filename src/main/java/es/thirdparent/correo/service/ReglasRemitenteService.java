package es.thirdparent.correo.service;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.correo.dto.ReglaForm;
import es.thirdparent.correo.dto.ReglaVista;
import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.correo.model.ReglaRemitente;
import es.thirdparent.correo.repository.CorreoLeidoRepository;
import es.thirdparent.correo.repository.ReglaRemitenteRepository;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;

/** Reglas de la familia que dicen de quién son los correos de un remitente; mandan sobre lo que diga la IA. */
@Service
public class ReglasRemitenteService {

    private final ReglaRemitenteRepository reglas;
    private final CorreoLeidoRepository correos;
    private final HijosService hijosService;
    private final Clock reloj;

    public ReglasRemitenteService(ReglaRemitenteRepository reglas, CorreoLeidoRepository correos,
            HijosService hijosService, Clock reloj) {
        this.reglas = reglas;
        this.correos = correos;
        this.hijosService = hijosService;
        this.reloj = reloj;
    }

    /**
     * Para quién es lo que llega de un remitente, si hay una regla que se aplica.
     *
     * @return los hijos de la regla; vacío si es de toda la familia. {@link Optional#empty()} si no hay regla
     */
    @Transactional(readOnly = true)
    public Optional<Set<Long>> para(Long familiaId, String remitente) {
        if (remitente == null) {
            return Optional.empty();
        }
        return reglas.findByFamiliaIdAndRemitente(familiaId, remitente).filter(ReglaRemitente::seAplica)
                .map(r -> r.isParaTodos() ? Set.<Long>of() : r.getHijos());
    }

    /** El remitente de un correo de la familia, para la regla; no encontrado si el correo no es suyo o no lo tiene. */
    @Transactional(readOnly = true)
    public String remitenteDe(Long familiaId, Long correoId) {
        return correos.findByIdAndFamiliaId(correoId, familiaId).map(CorreoLeido::getRemitente)
                .orElseThrow(NoEncontradoException::new);
    }

    /** Lo que dice ahora la regla del remitente de un correo, o un formulario vacío. */
    @Transactional(readOnly = true)
    public ReglaForm formulario(Long familiaId, Long correoId) {
        String remitente = remitenteOFallo(familiaId, correoId);
        ReglaForm form = new ReglaForm();
        reglas.findByFamiliaIdAndRemitente(familiaId, remitente).ifPresent(r -> {
            form.setParaTodos(r.isParaTodos());
            form.setHijos(r.getHijos().stream().sorted().toList());
        });
        return form;
    }

    /**
     * Guarda la regla del remitente de un correo; sustituye la que hubiera. Los hijos que no son de la familia se
     * ignoran.
     *
     * @return {@code false} si no queda de quién son (ni toda la familia ni ningún hijo de la familia)
     */
    @Transactional
    public boolean guardar(Long familiaId, Long correoId, ReglaForm form) {
        String remitente = remitenteOFallo(familiaId, correoId);
        Set<Long> deLaFamilia = new HashSet<>();
        hijosService.vistas(familiaId).forEach(h -> deLaFamilia.add(h.id()));
        Set<Long> hijos = new HashSet<>(form.getHijos());
        hijos.retainAll(deLaFamilia);
        if (!form.isParaTodos() && hijos.isEmpty()) {
            return false;
        }
        ReglaRemitente regla = reglas.findByFamiliaIdAndRemitente(familiaId, remitente)
                .orElseGet(() -> new ReglaRemitente(familiaId, remitente, reloj.instant()));
        regla.cambiar(form.isParaTodos(), hijos);
        reglas.save(regla);
        return true;
    }

    /** Las reglas de la familia que se aplican, por remitente. */
    @Transactional(readOnly = true)
    public List<ReglaVista> listar(Long familiaId) {
        List<HijoVista> hijos = hijosService.vistas(familiaId);
        return reglas.findByFamiliaIdOrderByRemitenteAsc(familiaId).stream().filter(ReglaRemitente::seAplica)
                .map(r -> new ReglaVista(r.getId(), r.getRemitente(), r.isParaTodos(),
                        hijos.stream().filter(h -> r.getHijos().contains(h.id())).toList()))
                .toList();
    }

    @Transactional
    public void borrar(Long familiaId, Long id) {
        reglas.delete(reglas.findByIdAndFamiliaId(id, familiaId).orElseThrow(NoEncontradoException::new));
    }

    private String remitenteOFallo(Long familiaId, Long correoId) {
        String remitente = remitenteDe(familiaId, correoId);
        if (remitente == null) {
            throw new NoEncontradoException();
        }
        return remitente;
    }
}
