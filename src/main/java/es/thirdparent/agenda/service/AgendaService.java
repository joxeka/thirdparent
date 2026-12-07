package es.thirdparent.agenda.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.dto.CitaDetalle;
import es.thirdparent.agenda.dto.CosaLigable;
import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.model.Agenda;
import es.thirdparent.agenda.repository.AgendaRepository;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.model.Hijo;
import es.thirdparent.hijos.repository.HijoRepository;

/** Agenda de una familia. Todo método recibe la familia de la sesión y solo toca sus datos. */
@Service
public class AgendaService {

    private final AgendaRepository agenda;
    private final HijoRepository hijos;
    private final Clock reloj;

    public AgendaService(AgendaRepository agenda, HijoRepository hijos, Clock reloj) {
        this.agenda = agenda;
        this.hijos = hijos;
        this.reloj = reloj;
    }

    /** Apariciones entre dos días, ambos incluidos, con las series ya desplegadas y ordenadas. */
    @Transactional(readOnly = true)
    public List<Ocurrencia> ocurrencias(Long familiaId, LocalDate desde, LocalDate hasta) {
        List<Ocurrencia> resultado = new ArrayList<>();
        for (Agenda a : agenda.enRango(familiaId, desde, hasta)) {
            List<HijoVista> deQuien = vistas(a);
            for (LocalDate dia = desde; !dia.isAfter(hasta); dia = dia.plusDays(1)) {
                if (a.ocurreEl(dia)) {
                    resultado.add(new Ocurrencia(a.getId(), a.getTitulo(), a.getTipo(), dia, a.getHoraInicio(),
                            a.getHoraFin(), a.isImportante(), a.seRepite(), deQuien));
                }
            }
        }
        resultado.sort(Ocurrencia.ORDEN);
        return resultado;
    }

    /** Una cosa de la familia para su ventana de detalle. */
    @Transactional(readOnly = true)
    public CitaDetalle detalle(Long familiaId, Long id) {
        Agenda a = buscar(familiaId, id);
        return new CitaDetalle(a.getId(), a.getTitulo(), a.getTipo(), a.getFecha(), a.getHoraInicio(),
                a.getHoraFin(), a.getNotas(), a.isImportante(), a.dias().stream().sorted().toList(),
                a.getFechaFin(), vistas(a));
    }

    @Transactional(readOnly = true)
    public AgendaForm formulario(Long familiaId, Long id) {
        Agenda a = buscar(familiaId, id);
        AgendaForm f = new AgendaForm();
        f.setTitulo(a.getTitulo());
        f.setTipo(a.getTipo());
        f.setFecha(a.getFecha());
        f.setHoraInicio(a.getHoraInicio());
        f.setHoraFin(a.getHoraFin());
        f.setNotas(a.getNotas());
        f.setHijos(a.getHijos().stream().map(Hijo::getId).toList());
        f.setRepite(a.seRepite());
        f.setDias(new ArrayList<>(a.dias()));
        f.setFechaFin(a.getFechaFin());
        f.setImportante(a.isImportante());
        return f;
    }

    @Transactional
    public Long crear(Long familiaId, AgendaForm form) {
        return crear(familiaId, form, null);
    }

    /** Alta de una cosa; {@code correoId} es el correo del que viene, o {@code null} si se apunta a mano. */
    @Transactional
    public Long crear(Long familiaId, AgendaForm form, Long correoId) {
        Agenda a = new Agenda(familiaId, reloj.instant());
        aplicar(familiaId, a, form);
        a.venirDeCorreo(correoId);
        return agenda.save(a).getId();
    }

    /** Correo del que viene la cosa, si vino de uno. */
    @Transactional(readOnly = true)
    public Optional<Long> correoDe(Long familiaId, Long id) {
        return Optional.ofNullable(buscar(familiaId, id).getCorreoId());
    }

    @Transactional
    public void actualizar(Long familiaId, Long id, AgendaForm form) {
        aplicar(familiaId, buscar(familiaId, id), form);
    }

    @Transactional
    public void borrar(Long familiaId, Long id) {
        agenda.delete(buscar(familiaId, id));
    }

    @Transactional
    public void alternarImportante(Long familiaId, Long id) {
        buscar(familiaId, id).alternarImportante();
    }

    /** Cosas de hoy en adelante que no se repiten, para ligarles pendientes. */
    @Transactional(readOnly = true)
    public List<CosaLigable> ligables(Long familiaId) {
        return agenda.findByFamiliaIdAndDiasSemanaIsNullAndFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(
                familiaId, LocalDate.now(reloj)).stream()
                .map(a -> new CosaLigable(a.getId(), a.getTitulo(), a.getFecha()))
                .toList();
    }

    /** Fecha de una cosa que no se repite, o vacío si no existe, es de otra familia o es una serie. */
    @Transactional(readOnly = true)
    public Optional<CosaLigable> ligable(Long familiaId, Long id) {
        return agenda.findByIdAndFamiliaId(id, familiaId)
                .filter(a -> !a.seRepite())
                .map(a -> new CosaLigable(a.getId(), a.getTitulo(), a.getFecha()));
    }

    /** Título y fecha de las cosas indicadas de la familia, por id, para decir a qué cita pertenece un pendiente. */
    @Transactional(readOnly = true)
    public java.util.Map<Long, CosaLigable> ligadas(Long familiaId, java.util.Collection<Long> ids) {
        if (ids.isEmpty()) {
            return java.util.Map.of();
        }
        return agenda.findAllById(ids).stream()
                .filter(a -> a.getFamiliaId().equals(familiaId))
                .collect(java.util.stream.Collectors.toMap(Agenda::getId,
                        a -> new CosaLigable(a.getId(), a.getTitulo(), a.getFecha())));
    }

    /** Cuántas cosas se borrarían con este hijo. */
    @Transactional(readOnly = true)
    public int contarSoloDeHijo(Long familiaId, Long hijoId) {
        return agenda.soloDeHijo(familiaId, hijoId).size();
    }

    /** Quita al hijo de todo lo suyo: lo que era solo suyo se borra y lo compartido se queda para sus hermanos. */
    @Transactional
    public void quitarHijo(Long familiaId, Long hijoId) {
        for (var cosa : agenda.conHijo(familiaId, hijoId)) {
            if (cosa.getHijos().size() == 1) {
                agenda.delete(cosa);
            } else {
                cosa.getHijos().removeIf(h -> h.getId().equals(hijoId));
            }
        }
    }

    private void aplicar(Long familiaId, Agenda a, AgendaForm form) {
        LinkedHashSet<Hijo> deQuien = new LinkedHashSet<>(
                form.getHijos().isEmpty() ? List.of() : hijos.findByFamiliaIdAndIdIn(familiaId, form.getHijos()));
        EnumSet<DayOfWeek> dias = form.isRepite() && !form.getDias().isEmpty()
                ? EnumSet.copyOf(form.getDias())
                : EnumSet.noneOf(DayOfWeek.class);
        a.actualizar(form.getTitulo(), form.getTipo(), form.getFecha(), form.getHoraInicio(), form.getHoraFin(),
                form.getNotas(), dias, form.getFechaFin(), deQuien);
        a.marcarImportante(form.isImportante());
    }

    private Agenda buscar(Long familiaId, Long id) {
        return agenda.findByIdAndFamiliaId(id, familiaId).orElseThrow(NoEncontradoException::new);
    }

    private static List<HijoVista> vistas(Agenda a) {
        return a.getHijos().stream()
                .sorted(Comparator.comparing(Hijo::getFechaNacimiento).thenComparing(Hijo::getId))
                .map(HijoVista::de)
                .toList();
    }
}
