package es.thirdparent.correo.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import jakarta.validation.Validator;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;

import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.comedor.dto.MenuGuardado;
import es.thirdparent.comedor.dto.MenuLeido;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.correo.model.EstadoCorreo;
import es.thirdparent.correo.model.Sugerencia;
import es.thirdparent.correo.repository.CorreoLeidoRepository;
import es.thirdparent.hijos.dto.HijoPistas;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Convierte un correo en cosas de la agenda y pendientes, sin revisión previa (design D5). No sabe de dónde viene
 * el correo. La IA se llama fuera de la transacción; todo lo que se crea de un correo va en una sola.
 */
@Service
public class ProcesadorCorreo {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("d 'de' MMMM",
            Locale.forLanguageTag("es-ES"));
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("H:mm");

    private final ClienteIa ia;
    private final AgendaService agenda;
    private final PendientesService pendientes;
    private final HijosService hijos;
    private final CorreoLeidoRepository correos;
    private final Validator validador;
    private final TransactionTemplate transaccion;
    private final Clock reloj;
    private final DescargaEnlaces descargas;
    private final ReglasRemitenteService reglas;
    private final ComedorService comedor;

    public ProcesadorCorreo(ClienteIa ia, AgendaService agenda, PendientesService pendientes, HijosService hijos,
            CorreoLeidoRepository correos, Validator validador, PlatformTransactionManager transacciones,
            Clock reloj, DescargaEnlaces descargas, ReglasRemitenteService reglas, ComedorService comedor) {
        this.ia = ia;
        this.comedor = comedor;
        this.reglas = reglas;
        this.descargas = descargas;
        this.agenda = agenda;
        this.pendientes = pendientes;
        this.hijos = hijos;
        this.correos = correos;
        this.validador = validador;
        this.transaccion = new TransactionTemplate(transacciones);
        this.reloj = reloj;
    }

    /**
     * Procesa un correo ya registrado en el historial.
     *
     * @throws IaNoDisponibleException si la IA falla; el correo no cambia y se puede reintentar
     */
    public EstadoCorreo procesar(Long familiaId, Long correoId, CorreoEntrante correo) {
        List<HijoVista> deLaFamilia = hijos.vistas(familiaId);
        List<String> revisar = new ArrayList<>();
        List<Adjunto> enviados = new ArrayList<>();
        List<Adjunto> adjuntos = new ArrayList<>(correo.adjuntos());
        if (!correo.enlaces().isEmpty()) {
            DescargaEnlaces.Descargas d = descargas.descargar(correo.enlaces());
            adjuntos.addAll(d.adjuntos());
            d.fallidos().forEach(n -> revisar.add("No se ha podido descargar «" + n + "» desde el enlace del correo."));
        }
        for (Adjunto a : adjuntos) {
            if (a.seEnvia()) {
                enviados.add(a);
            } else if (a.esPdf() || a.esImagen()) {
                revisar.add("El adjunto «" + a.nombre() + "» es demasiado grande y no se ha leído.");
            } else {
                revisar.add("El adjunto «" + a.nombre() + "» no se ha enviado: solo se leen PDF e imágenes.");
            }
        }
        Extraccion leida = ia.extraer(correo, enviados,
                hijos.pistas(familiaId).stream().map(HijoPistas::descripcion).toList());
        // Una regla por remitente manda sobre lo que diga la IA de para quién es.
        Extraccion extraccion = reglas.para(familiaId, correo.remitente())
                .map(ids -> conHijos(leida, deLaFamilia.stream().filter(h -> ids.contains(h.id()))
                        .map(HijoVista::nombre).toList()))
                .orElse(leida);
        revisar.addAll(extraccion.porRevisar());
        return transaccion.execute(estado -> aplicar(familiaId, correoId, correo.remitente(), extraccion,
                deLaFamilia, revisar));
    }

    private record Ligable(Long id, LocalDate fecha) {
    }

    /** La misma extracción, con todo para esos hijos (ninguno: toda la familia). */
    private static Extraccion conHijos(Extraccion e, List<String> nombres) {
        return new Extraccion(e.cosas().stream().map(c -> new Extraccion.Cosa(c.clase(), c.titulo(), c.tipo(),
                c.fecha(), c.horaInicio(), c.horaFin(), nombres, c.material(), c.ligadaA(), c.notas())).toList(),
                e.porRevisar(), e.nadaQueApuntar(), e.menu());
    }

    private EstadoCorreo aplicar(Long familiaId, Long correoId, String remitente, Extraccion extraccion,
            List<HijoVista> deLaFamilia, List<String> revisar) {
        CorreoLeido registro = correos.findByIdAndFamiliaId(correoId, familiaId)
                .orElseThrow(NoEncontradoException::new);
        registro.anotarRemitente(remitente);
        List<String> creado = new ArrayList<>();
        List<String> yaEstaban = new ArrayList<>();
        List<String> pasadas = new ArrayList<>();
        List<Sugerencia> sugerencias = new ArrayList<>();
        LocalDate hoy = LocalDate.now(reloj);
        Set<Integer> agendaPasada = new HashSet<>();
        Map<Integer, Ligable> agendaPorPosicion = new HashMap<>();

        List<Extraccion.Cosa> cosas = extraccion.cosas();
        for (int i = 0; i < cosas.size(); i++) {
            Extraccion.Cosa cosa = cosas.get(i);
            if (!cosa.esAgenda()) {
                continue;
            }
            Optional<AgendaForm> form = formAgenda(familiaId, cosa, deLaFamilia, revisar);
            if (form.isEmpty()) {
                sugerencias.add(sugerencia(cosa, deLaFamilia, null));
                continue;
            }
            AgendaForm f = form.get();
            if (f.getFecha().isBefore(hoy)) {
                // Solo se apunta lo de hoy en adelante: lo pasado no se crea ni se revisa.
                pasadas.add("«" + f.getTitulo() + "» ya ha pasado.");
                agendaPasada.add(i);
                continue;
            }
            Optional<Ocurrencia> igual = agenda.ocurrencias(familiaId, f.getFecha(), f.getFecha()).stream()
                    .filter(o -> o.tipo() == f.getTipo() && Textos.parecidos(o.titulo(), f.getTitulo()))
                    .findFirst();
            if (igual.isPresent()) {
                yaEstaban.add("«" + igual.get().titulo() + "» ya estaba apuntado.");
                if (!igual.get().repetida()) {
                    agendaPorPosicion.put(i, new Ligable(igual.get().id(), f.getFecha()));
                }
            } else {
                Long id = agenda.crear(familiaId, f, correoId);
                agendaPorPosicion.put(i, new Ligable(id, f.getFecha()));
                creado.add(f.getTitulo() + " (" + DIA.format(f.getFecha()) + ")");
            }
        }
        for (Extraccion.Cosa cosa : cosas) {
            if (cosa.esAgenda()) {
                continue;
            }
            LocalDate propia = fecha(cosa.fecha());
            if (propia != null ? propia.isBefore(hoy)
                    : cosa.ligadaA() != null && agendaPasada.contains(cosa.ligadaA())) {
                pasadas.add("«" + titulo(cosa) + "» ya ha pasado.");
                continue;
            }
            Optional<PendienteForm> form = formPendiente(cosa, deLaFamilia, agendaPorPosicion, revisar);
            if (form.isEmpty()) {
                Ligable ligada = cosa.ligadaA() == null ? null : agendaPorPosicion.get(cosa.ligadaA());
                sugerencias.add(sugerencia(cosa, deLaFamilia, ligada == null ? null : ligada.fecha()));
                continue;
            }
            PendienteForm f = form.get();
            Optional<String> igual = pendientes.sinHacerEl(familiaId, f.getFechaLimite(), f.getTipo()).values()
                    .stream().filter(t -> Textos.parecidos(t, f.getTitulo())).findFirst();
            if (igual.isPresent()) {
                yaEstaban.add("«" + igual.get() + "» ya estaba apuntado.");
            } else {
                pendientes.crear(familiaId, f, correoId);
                creado.add(f.getTitulo() + " (antes del " + DIA.format(f.getFechaLimite()) + ")");
            }
        }
        if (extraccion.menu() != null) {
            guardarMenu(familiaId, correoId, extraccion.menu(), creado, revisar);
        }

        EstadoCorreo estado;
        if (!revisar.isEmpty()) {
            estado = EstadoCorreo.POR_REVISAR;
        } else if (!creado.isEmpty()) {
            estado = EstadoCorreo.CREADO;
        } else if (!yaEstaban.isEmpty()) {
            estado = EstadoCorreo.YA_ESTABA;
        } else {
            estado = EstadoCorreo.SIN_NADA;
        }
        List<String> motivos = new ArrayList<>(revisar);
        motivos.addAll(yaEstaban);
        motivos.addAll(pasadas);
        registro.procesado(estado, creado, motivos, sugerencias, reloj.instant());
        return estado;
    }

    /** El menú del comedor va a sus menús, no a la agenda (spec comedor, «Menú desde el correo»). */
    private void guardarMenu(Long familiaId, Long correoId, Extraccion.Menu menu, List<String> creado,
            List<String> revisar) {
        List<MenuLeido.Dia> dias = menu.dias().stream()
                .map(d -> new MenuLeido.Dia(fecha(d.fecha()), d.primero(), d.segundo(), d.postre()))
                .filter(d -> d.fecha() != null).toList();
        Optional<MenuGuardado> guardado = comedor.guardar(familiaId,
                new MenuLeido(menu.nombre(), menu.cambioPuntual(), dias), correoId);
        if (guardado.isEmpty()) {
            revisar.add("No se ha podido leer el menú del comedor.");
            return;
        }
        MenuGuardado g = guardado.get();
        String cuando = g.desde().equals(g.hasta()) ? "el " + DIA.format(g.desde())
                : "del " + DIA.format(g.desde()) + " al " + DIA.format(g.hasta());
        creado.add((g.cambioPuntual() ? "Cambio en el menú del comedor «" : "Menú del comedor «") + g.nombre() + "»: "
                + (g.dias() == 1 ? "1 día, " : g.dias() + " días, ") + cuando);
    }

    /** Lo que no se pudo apuntar solo, tal como lo dio la IA pero con fechas y horas comprobadas. */
    private static Sugerencia sugerencia(Extraccion.Cosa cosa, List<HijoVista> deLaFamilia, LocalDate fechaLigada) {
        LocalDate f = fecha(cosa.fecha());
        if (f == null) {
            f = fechaLigada;
        }
        LocalTime inicio = hora(cosa.horaInicio());
        LocalTime fin = hora(cosa.horaFin());
        return new Sugerencia(cosa.esAgenda() ? "agenda" : "pendiente", titulo(cosa),
                cosa.esAgenda() ? tipoAgenda(cosa.tipo()).name() : tipoPendiente(cosa.tipo()).name(),
                f == null ? null : f.toString(), inicio == null ? null : inicio.toString(),
                fin == null ? null : fin.toString(), hijosDe(cosa, deLaFamilia),
                notas(cosa.notas()) == null ? null : recortar(notas(cosa.notas()), 300),
                cosa.material().stream().map(m -> recortar(m.strip(), PendienteForm.MATERIAL_MAX))
                        .filter(m -> !m.isEmpty()).limit(10).toList(),
                false);
    }

    private Optional<AgendaForm> formAgenda(Long familiaId, Extraccion.Cosa cosa, List<HijoVista> deLaFamilia,
            List<String> revisar) {
        String titulo = titulo(cosa);
        LocalDate fecha = fecha(cosa.fecha());
        if (fecha == null) {
            revisar.add("Falta la fecha de «" + titulo + "».");
            return Optional.empty();
        }
        AgendaForm f = new AgendaForm();
        f.setTitulo(titulo);
        f.setTipo(tipoAgenda(cosa.tipo()));
        f.setFecha(fecha);
        f.setHoraInicio(hora(cosa.horaInicio()));
        f.setHoraFin(hora(cosa.horaFin()));
        f.setNotas(notas(cosa.notas()));
        f.setHijos(hijosDe(cosa, deLaFamilia));
        Errors errores = validar(f);
        f.validarCruzado(errores);
        if (errores.hasFieldErrors("horaFin")) {
            f.setHoraFin(null); // una hora de fin rara no impide apuntar la cosa
            errores = validar(f);
            f.validarCruzado(errores);
        }
        return aceptar(f, errores, titulo, revisar);
    }

    private Optional<PendienteForm> formPendiente(Extraccion.Cosa cosa, List<HijoVista> deLaFamilia,
            Map<Integer, Ligable> agendaPorPosicion, List<String> revisar) {
        String titulo = titulo(cosa);
        Ligable ligada = cosa.ligadaA() == null ? null : agendaPorPosicion.get(cosa.ligadaA());
        LocalDate fecha = fecha(cosa.fecha());
        if (fecha == null && ligada != null) {
            fecha = ligada.fecha();
        }
        if (fecha == null) {
            revisar.add("Falta la fecha límite de «" + titulo + "».");
            return Optional.empty();
        }
        PendienteForm f = new PendienteForm();
        f.setTitulo(titulo);
        f.setTipo(tipoPendiente(cosa.tipo()));
        f.setFechaLimite(fecha);
        f.setNotas(notas(cosa.notas()));
        f.setHijos(hijosDe(cosa, deLaFamilia));
        // La fecha límite no puede pasar de la cosa a la que pertenece: si la IA se equivoca, no se liga.
        if (ligada != null && !fecha.isAfter(ligada.fecha())) {
            f.setAgendaId(ligada.id());
        }
        f.setMaterial(String.join("\n", cosa.material().stream()
                .map(m -> recortar(m.strip(), PendienteForm.MATERIAL_MAX)).filter(m -> !m.isEmpty()).toList()));
        Errors errores = validar(f);
        f.validarCruzado(errores);
        return aceptar(f, errores, titulo, revisar);
    }

    private Errors validar(Object form) {
        Errors errores = new BeanPropertyBindingResult(form, "form");
        validador.validate(form).forEach(v -> errores.rejectValue(v.getPropertyPath().toString(), "invalido",
                v.getMessage()));
        return errores;
    }

    private static <T> Optional<T> aceptar(T form, Errors errores, String titulo, List<String> revisar) {
        if (errores.hasErrors()) {
            revisar.add("No se ha podido apuntar «" + titulo + "»: "
                    + errores.getAllErrors().getFirst().getDefaultMessage());
            return Optional.empty();
        }
        return Optional.of(form);
    }

    private static List<Long> hijosDe(Extraccion.Cosa cosa, List<HijoVista> deLaFamilia) {
        return deLaFamilia.stream()
                .filter(h -> cosa.hijos().stream().anyMatch(n -> Textos.mismoNombre(h.nombre(), n)))
                .map(HijoVista::id)
                .toList();
    }

    private static String titulo(Extraccion.Cosa cosa) {
        String t = cosa.titulo() == null ? "" : cosa.titulo().strip();
        return t.isEmpty() ? "Sin título" : recortar(t, 100);
    }

    private static String notas(String notas) {
        return notas == null ? null : recortar(notas.strip(), 1000);
    }

    private static String recortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }

    private static LocalDate fecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalTime hora(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(texto.strip().length() > 5 ? texto.strip().substring(0, 5) : texto.strip(), HORA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static TipoAgenda tipoAgenda(String tipo) {
        try {
            return TipoAgenda.valueOf(tipo);
        } catch (IllegalArgumentException | NullPointerException e) {
            return TipoAgenda.OTRO;
        }
    }

    private static TipoPendiente tipoPendiente(String tipo) {
        try {
            return TipoPendiente.valueOf(tipo);
        } catch (IllegalArgumentException | NullPointerException e) {
            return TipoPendiente.OTRO;
        }
    }
}
