package es.thirdparent.pendientes.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.dto.CosaLigable;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.model.Hijo;
import es.thirdparent.hijos.repository.HijoRepository;
import es.thirdparent.pendientes.dto.PendienteDetalle;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.dto.PendienteVista.MaterialVista;
import es.thirdparent.pendientes.model.Pendiente;
import es.thirdparent.pendientes.repository.PendienteRepository;

/** Pendientes de una familia. Todo método recibe la familia de la sesión y solo toca sus datos. */
@Service
public class PendientesService {

    private final PendienteRepository pendientes;
    private final HijoRepository hijos;
    private final AgendaService agendaService;
    private final Clock reloj;

    public PendientesService(PendienteRepository pendientes, HijoRepository hijos, AgendaService agendaService,
            Clock reloj) {
        this.pendientes = pendientes;
        this.hijos = hijos;
        this.agendaService = agendaService;
        this.reloj = reloj;
    }

    /** Sin hacer, por fecha límite: los vencidos quedan primero. */
    @Transactional(readOnly = true)
    public List<PendienteVista> sinHacer(Long familiaId) {
        return vistas(familiaId, pendientes.findByFamiliaIdAndHechoFalseOrderByFechaLimiteAscIdAsc(familiaId));
    }

    /** Hechos con fecha límite entre dos días, ambos incluidos. */
    @Transactional(readOnly = true)
    public List<PendienteVista> hechosEntre(Long familiaId, LocalDate desde, LocalDate hasta) {
        return vistas(familiaId, pendientes
                .findByFamiliaIdAndHechoTrueAndFechaLimiteBetweenOrderByFechaLimiteAscIdAsc(familiaId, desde, hasta));
    }

    /** Lo que hay que preparar para una cosa de la agenda: primero lo que falta, por fecha límite; después lo hecho. */
    @Transactional(readOnly = true)
    public List<PendienteVista> deCita(Long familiaId, Long agendaId) {
        return vistas(familiaId,
                pendientes.findByFamiliaIdAndAgendaIdOrderByHechoAscFechaLimiteAscIdAsc(familiaId, agendaId));
    }

    /** Un pendiente de la familia para su ventana de detalle, con sus notas. */
    @Transactional(readOnly = true)
    public PendienteDetalle detalle(Long familiaId, Long id) {
        Pendiente p = buscar(familiaId, id);
        return new PendienteDetalle(vistas(familiaId, List.of(p)).get(0), p.getNotas());
    }

    @Transactional(readOnly = true)
    public List<PendienteVista> hechos(Long familiaId) {
        return vistas(familiaId, pendientes.findByFamiliaIdAndHechoTrueOrderByFechaLimiteDescIdDesc(familiaId));
    }

    @Transactional(readOnly = true)
    public PendienteForm formulario(Long familiaId, Long id) {
        Pendiente p = buscar(familiaId, id);
        PendienteForm f = new PendienteForm();
        f.setTitulo(p.getTitulo());
        f.setTipo(p.getTipo());
        f.setFechaLimite(p.getFechaLimite());
        f.setNotas(p.getNotas());
        f.setHijos(p.getHijos().stream().map(Hijo::getId).toList());
        f.setAgendaId(p.getAgendaId());
        f.setMaterial(String.join("\n", p.getMateriales().stream().map(m -> m.getTexto()).toList()));
        f.setImportante(p.isImportante());
        return f;
    }

    /** Formulario de alta; si se liga a una cosa de la agenda, propone su fecha y sus hijos. */
    @Transactional(readOnly = true)
    public PendienteForm nuevo(Long familiaId, Long agendaId) {
        PendienteForm f = new PendienteForm();
        if (agendaId != null) {
            agendaService.ligable(familiaId, agendaId).ifPresent(c -> {
                f.setAgendaId(c.id());
                f.setFechaLimite(c.fecha());
                f.setHijos(agendaService.formulario(familiaId, c.id()).getHijos());
            });
        }
        return f;
    }

    @Transactional
    public Long crear(Long familiaId, PendienteForm form) {
        return crear(familiaId, form, null);
    }

    /** Alta de un pendiente; {@code correoId} es el correo del que viene, o {@code null} si se apunta a mano. */
    @Transactional
    public Long crear(Long familiaId, PendienteForm form, Long correoId) {
        Pendiente p = new Pendiente(familiaId, reloj.instant());
        aplicar(familiaId, p, form);
        p.venirDeCorreo(correoId);
        return pendientes.save(p).getId();
    }

    /** Correo del que viene el pendiente, si vino de uno. */
    @Transactional(readOnly = true)
    public Optional<Long> correoDe(Long familiaId, Long id) {
        return Optional.ofNullable(buscar(familiaId, id).getCorreoId());
    }

    /** Pendientes sin hacer con esa fecha límite, de cualquier tipo, por id y título, para no apuntar uno repetido. */
    @Transactional(readOnly = true)
    public Map<Long, String> sinHacerEl(Long familiaId, LocalDate fechaLimite) {
        Map<Long, String> resultado = new java.util.LinkedHashMap<>();
        pendientes.findByFamiliaIdAndHechoFalseAndFechaLimite(familiaId, fechaLimite)
                .forEach(p -> resultado.put(p.getId(), p.getTitulo()));
        return resultado;
    }

    @Transactional
    public void actualizar(Long familiaId, Long id, PendienteForm form) {
        aplicar(familiaId, buscar(familiaId, id), form);
    }

    @Transactional
    public void alternarHecho(Long familiaId, Long id) {
        buscar(familiaId, id).alternarHecho();
    }

    @Transactional
    public void alternarImportante(Long familiaId, Long id) {
        buscar(familiaId, id).alternarImportante();
    }

    @Transactional
    public void alternarMaterial(Long familiaId, Long id, int posicion) {
        buscar(familiaId, id).alternarMaterial(posicion);
    }

    @Transactional
    public void borrar(Long familiaId, Long id) {
        pendientes.delete(buscar(familiaId, id));
    }

    @Transactional(readOnly = true)
    public int contarSoloDeHijo(Long familiaId, Long hijoId) {
        return pendientes.soloDeHijo(familiaId, hijoId).size();
    }

    /** Quita al hijo de todo lo suyo: lo que era solo suyo se borra y lo compartido se queda para sus hermanos. */
    @Transactional
    public void quitarHijo(Long familiaId, Long hijoId) {
        for (var cosa : pendientes.conHijo(familiaId, hijoId)) {
            if (cosa.getHijos().size() == 1) {
                pendientes.delete(cosa);
            } else {
                cosa.getHijos().removeIf(h -> h.getId().equals(hijoId));
            }
        }
    }

    private void aplicar(Long familiaId, Pendiente p, PendienteForm form) {
        Long agendaId = null;
        if (form.getAgendaId() != null) {
            CosaLigable cosa = agendaService.ligable(familiaId, form.getAgendaId())
                    .orElseThrow(NoEncontradoException::new);
            if (form.getFechaLimite().isAfter(cosa.fecha())) {
                throw new FechaLimitePosteriorException(cosa.fecha());
            }
            agendaId = cosa.id();
        }
        LinkedHashSet<Hijo> deQuien = new LinkedHashSet<>(
                form.getHijos().isEmpty() ? List.of() : hijos.findByFamiliaIdAndIdIn(familiaId, form.getHijos()));
        p.actualizar(form.getTitulo(), form.getTipo(), form.getFechaLimite(), form.getNotas(), agendaId, deQuien,
                form.elementosDeMaterial());
        p.marcarImportante(form.isImportante());
    }

    private Pendiente buscar(Long familiaId, Long id) {
        return pendientes.findByIdAndFamiliaId(id, familiaId).orElseThrow(NoEncontradoException::new);
    }

    private List<PendienteVista> vistas(Long familiaId, List<Pendiente> lista) {
        LocalDate hoy = LocalDate.now(reloj);
        Map<Long, CosaLigable> citas = agendaService.ligadas(familiaId,
                lista.stream().map(Pendiente::getAgendaId).filter(Objects::nonNull).distinct().toList());
        return lista.stream().map(p -> new PendienteVista(p.getId(), p.getTitulo(), p.getTipo(), p.getFechaLimite(),
                p.isHecho(), p.isImportante(), !p.isHecho() && p.getFechaLimite().isBefore(hoy),
                p.getHijos().stream()
                        .sorted(Comparator.comparing(Hijo::getFechaNacimiento).thenComparing(Hijo::getId))
                        .map(HijoVista::de).toList(),
                IntStream.range(0, p.getMateriales().size())
                        .mapToObj(i -> new MaterialVista(i, p.getMateriales().get(i).getTexto(),
                                p.getMateriales().get(i).isComprado()))
                        .toList(),
                cita(citas, p.getAgendaId()).map(CosaLigable::titulo).orElse(null), p.getAgendaId(),
                cita(citas, p.getAgendaId()).map(CosaLigable::fecha).orElse(null))).toList();
    }

    private static Optional<CosaLigable> cita(Map<Long, CosaLigable> citas, Long agendaId) {
        return agendaId == null ? Optional.empty() : Optional.ofNullable(citas.get(agendaId));
    }
}
