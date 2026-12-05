package es.thirdparent.asistente.service;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;

import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.asistente.dto.CosaRevision;
import es.thirdparent.asistente.dto.Opcion;
import es.thirdparent.asistente.dto.Turno;
import es.thirdparent.asistente.model.Borrador;
import es.thirdparent.asistente.model.Preparacion;
import es.thirdparent.asistente.model.Pregunta;
import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.common.web.RutaAgenda;
import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.service.Extraccion.Cosa;
import es.thirdparent.correo.service.IaNoDisponibleException;
import es.thirdparent.hijos.dto.HijoPistas;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * El asistente «Apuntar hablando». La IA entiende las frases; qué preguntar lo deciden reglas fijas de aquí, y lo
 * entendido se guarda con los mismos servicios y reglas que los formularios. Todo método recibe la familia de la
 * sesión y solo toca sus datos.
 */
@Service
public class AsistenteService {

    private static final Locale ES = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES);
    private static final int TITULO_MAX = 100;
    private static final int NOTAS_MAX = 1000;

    private final SesionAsistente sesion;
    private final InterpreteAsistente interprete;
    private final HijosService hijosService;
    private final AgendaService agendaService;
    private final PendientesService pendientesService;
    private final CorreoAjustes ajustes;
    private final Validator validador;
    private final Clock reloj;

    public AsistenteService(SesionAsistente sesion, InterpreteAsistente interprete, HijosService hijosService,
            AgendaService agendaService, PendientesService pendientesService, CorreoAjustes ajustes,
            Validator validador, Clock reloj) {
        this.sesion = sesion;
        this.interprete = interprete;
        this.hijosService = hijosService;
        this.agendaService = agendaService;
        this.pendientesService = pendientesService;
        this.ajustes = ajustes;
        this.validador = validador;
        this.reloj = reloj;
    }

    /** ¿Se ofrece el asistente? Solo con la clave del servicio de IA configurada. */
    public boolean disponible() {
        return ajustes.iaConfigurada();
    }

    /** Una frase libre, dicha o escrita. */
    public Turno frase(Long familiaId, String texto) {
        String frase = texto == null ? "" : texto.strip();
        if (frase.isEmpty()) {
            return Turno.decir("No te he oído. ¿Qué quieres apuntar?");
        }
        Borrador b = sesion.de(familiaId);
        if (!b.empezado()) {
            b.setFrase(frase);
        }
        List<HijoPistas> pistas = hijosService.pistas(familiaId);
        Interpretacion i;
        try {
            i = interprete.interpretar(b, frase, pistas, hoy());
        } catch (IaNoDisponibleException e) {
            return Turno.conFormulario("Ahora mismo no he podido entenderlo. Puedes apuntarlo en el formulario.");
        }
        if (i.semanal()) {
            return Turno.conFormulario("Lo que se repite cada semana se apunta en el formulario, donde eliges los días.");
        }
        Pregunta pregunta = b.getPregunta();
        boolean algo = !i.cosas().isEmpty();
        if (!i.entendida() || (!algo && !b.empezado())) {
            if (!b.empezado()) {
                return Turno.decir("No he entendido qué quieres apuntar. Prueba con algo como «la tutoría de Lucía el "
                        + "jueves a las 5».");
            }
            return siguiente(b, pistas, "No te he entendido.");
        }
        aplicar(b, i, pistas);
        if (pregunta == Pregunta.PREPARAR && b.getPreparar() == null) {
            // Ni un no ni qué preparar: se toma como un sí y se pregunta qué.
            b.setPreparar(true);
        }
        return siguiente(b, pistas, null);
    }

    /** Una respuesta rápida pulsada; no llama a la IA. */
    public Turno responder(Long familiaId, Pregunta campo, String valor) {
        Borrador b = sesion.actual(familiaId);
        if (b == null || campo == null || campo != b.getPregunta() || valor == null) {
            return Turno.decir("Esa pregunta ya no está abierta. ¿Qué quieres apuntar?");
        }
        List<HijoPistas> pistas = hijosService.pistas(familiaId);
        switch (campo) {
            case FECHA -> {
                LocalDate fecha = fecha(valor);
                if (fecha != null && !fecha.isBefore(hoy())) {
                    b.setFecha(fecha);
                    b.setFechaPasada(false);
                }
            }
            case HIJOS -> {
                Set<Long> deLaFamilia = pistas.stream().map(HijoPistas::id).collect(Collectors.toSet());
                switch (valor) {
                    case "familia" -> b.setHijos(List.of());
                    case "todos" -> b.setHijos(new ArrayList<>(deLaFamilia.stream().sorted().toList()));
                    default -> {
                        Long id = numero(valor);
                        if (id != null && deLaFamilia.contains(id)) {
                            b.setHijos(List.of(id));
                        }
                    }
                }
                if (b.getHijos() != null) {
                    b.setHijosAPreguntar(false);
                }
            }
            case HORA -> {
                if ("todo".equals(valor)) {
                    b.setHoraInicio(null);
                    b.setHoraFin(null);
                }
            }
            case PREPARAR, QUE_PREPARAR -> {
                if ("no".equals(valor)) {
                    b.setPreparar(false);
                    b.setPreparacion(null);
                }
            }
        }
        return siguiente(b, pistas, null);
    }

    /** «Cambiar» un dato desde la revisión: se vuelve a preguntar. */
    public Turno cambiar(Long familiaId, Pregunta campo) {
        Borrador b = sesion.actual(familiaId);
        if (b == null || !b.empezado() || campo == null) {
            return Turno.decir("No hay nada que cambiar. ¿Qué quieres apuntar?");
        }
        switch (campo) {
            case FECHA -> b.setFecha(null);
            case HIJOS -> {
                b.setHijos(null);
                b.setHijosAPreguntar(true);
            }
            case HORA -> {
                b.setHoraInicio(null);
                b.setHoraFin(null);
                b.setHoraPreguntada(false);
            }
            case PREPARAR, QUE_PREPARAR -> {
                b.setPreparar(null);
                b.setPreparacion(null);
                b.setQuePrepararPreguntado(false);
            }
        }
        return siguiente(b, hijosService.pistas(familiaId), null);
    }

    public Turno descartar() {
        sesion.olvidar();
        return Turno.decir("Vale, no apunto nada. ¿Qué quieres apuntar?");
    }

    /** Guarda lo entendido: la cita y lo que hay que preparar para ella, las dos cosas o ninguna. */
    @Transactional
    public Turno apuntar(Long familiaId) {
        Borrador b = sesion.actual(familiaId);
        if (b == null || !b.isEnRevision()) {
            return Turno.decir("Aún no hay nada listo para apuntar. ¿Qué quieres apuntar?");
        }
        String error;
        String apuntado;
        LocalDate fecha = b.getFecha();
        if (b.isAgenda()) {
            AgendaForm cita = formularioAgenda(b);
            error = errores(cita, cita::validarCruzado);
            PendienteForm preparar = b.getPreparacion() == null ? null : formularioPreparacion(b, null);
            if (error == null && preparar != null) {
                error = errores(preparar, preparar::validarCruzado);
            }
            if (error != null) {
                return Turno.conFormulario("No he podido apuntarlo: " + error, "Puedes terminarlo en el formulario.");
            }
            Long id = agendaService.crear(familiaId, cita);
            apuntado = cita.getTitulo() + ", " + DIA.format(fecha)
                    + (cita.getHoraInicio() == null ? "" : " a las " + cita.getHoraInicio());
            if (preparar != null) {
                preparar.setAgendaId(id);
                pendientesService.crear(familiaId, preparar);
                apuntado += ", y «" + preparar.getTitulo() + "» para prepararlo antes";
            }
        } else {
            PendienteForm pendiente = formularioPendiente(b);
            error = errores(pendiente, pendiente::validarCruzado);
            if (error != null) {
                return Turno.conFormulario("No he podido apuntarlo: " + error, "Puedes terminarlo en el formulario.");
            }
            pendientesService.crear(familiaId, pendiente);
            apuntado = pendiente.getTitulo() + ", antes del " + DIA.format(fecha);
        }
        sesion.olvidar();
        return Turno.hecho(apuntado + ".", b.isAgenda() ? RutaAgenda.para(fecha, hoy())
                : RutaAgenda.paraPendiente(fecha, hoy()));
    }

    /** ¿Lo entendido es un pendiente suelto, que se abre en su formulario? Si no, en el de la agenda. */
    public boolean esPendiente(Long familiaId) {
        Borrador b = sesion.actual(familiaId);
        return b != null && b.empezado() && !b.isAgenda();
    }

    /** Formulario de la agenda relleno con lo entendido; si no se entendió nada, con la frase como título. */
    public AgendaForm formularioAgenda(Long familiaId) {
        Borrador b = sesion.actual(familiaId);
        if (b == null) {
            return new AgendaForm();
        }
        return formularioAgenda(b);
    }

    /** Formulario del pendiente relleno con lo entendido: el suelto o, si {@code agendaId}, lo que se prepara para ella. */
    public PendienteForm formularioPendiente(Long familiaId, Long agendaId) {
        Borrador b = sesion.actual(familiaId);
        if (b == null) {
            return pendientesService.nuevo(familiaId, agendaId);
        }
        if (agendaId != null) {
            PendienteForm f = pendientesService.nuevo(familiaId, agendaId);
            if (b.getPreparacion() != null) {
                PendienteForm p = formularioPreparacion(b, f.getFechaLimite());
                p.setAgendaId(f.getAgendaId());
                p.setHijos(f.getHijos());
                return p;
            }
            return f;
        }
        return formularioPendiente(b);
    }

    /** ¿Queda por apuntar lo que hay que preparar de lo entendido? */
    public boolean quedaPreparacion(Long familiaId) {
        Borrador b = sesion.actual(familiaId);
        return b != null && b.getPreparacion() != null;
    }

    public void olvidar() {
        sesion.olvidar();
    }

    // ---------- Qué preguntar ----------

    private Turno siguiente(Borrador b, List<HijoPistas> pistas, String antes) {
        List<String> mensajes = new ArrayList<>();
        if (antes != null) {
            mensajes.add(antes);
        }
        b.setEnRevision(false);
        if (b.getHijos() == null && !b.isHijosAPreguntar()) {
            if (pistas.size() == 1) {
                b.setHijos(List.of(pistas.get(0).id()));
            } else if (pistas.isEmpty()) {
                b.setHijos(List.of());
            }
        }
        if (b.getFecha() == null) {
            if (b.isFechaPasada()) {
                mensajes.add("Esa fecha ya ha pasado.");
                b.setFechaPasada(false);
            }
            mensajes.add(b.isAgenda() ? "¿Qué día es?" : "¿Para qué día tiene que estar hecho?");
            LocalDate hoy = hoy();
            return pregunta(b, Pregunta.FECHA, mensajes, List.of(new Opcion("Hoy", hoy.toString()),
                    new Opcion("Mañana", hoy.plusDays(1).toString()),
                    new Opcion("Pasado mañana", hoy.plusDays(2).toString())));
        }
        if (b.getHijos() == null) {
            mensajes.add("¿Para quién es?");
            List<Opcion> opciones = new ArrayList<>();
            hijosService.vistas(b.getFamiliaId())
                    .forEach(h -> opciones.add(new Opcion(h.nombre(), h.id().toString(), h.color())));
            if (pistas.size() > 1) {
                opciones.add(new Opcion(pistas.size() == 2 ? "Los dos" : "Todos", "todos"));
            }
            opciones.add(new Opcion("Toda la familia", "familia"));
            return pregunta(b, Pregunta.HIJOS, mensajes, opciones);
        }
        if (b.isAgenda() && b.getHoraInicio() == null && !b.isHoraPreguntada()) {
            b.setHoraPreguntada(true);
            mensajes.add("¿A qué hora?");
            return pregunta(b, Pregunta.HORA, mensajes, List.of(new Opcion("Es todo el día", "todo")));
        }
        if (b.isAgenda() && b.getPreparar() == null) {
            mensajes.add("¿Hay que preparar o llevar algo para «" + b.getTitulo() + "»?");
            return pregunta(b, Pregunta.PREPARAR, mensajes, List.of(new Opcion("No, nada", "no")));
        }
        if (b.isAgenda() && Boolean.TRUE.equals(b.getPreparar()) && b.getPreparacion() == null) {
            if (!b.isQuePrepararPreguntado()) {
                b.setQuePrepararPreguntado(true);
                mensajes.add("¿Qué hay que preparar?");
                return pregunta(b, Pregunta.QUE_PREPARAR, mensajes, List.of(new Opcion("Nada, me he equivocado", "no")));
            }
            b.setPreparar(false);
        }
        b.setPregunta(null);
        b.setEnRevision(true);
        Turno revision = Turno.revisar(revision(b));
        if (mensajes.isEmpty()) {
            return revision;
        }
        mensajes.addAll(revision.mensajes());
        return new Turno(mensajes, null, null, revision.revision(), null, null, false);
    }

    private static Turno pregunta(Borrador b, Pregunta p, List<String> mensajes, List<Opcion> opciones) {
        b.setPregunta(p);
        return Turno.preguntar(mensajes, p, opciones);
    }

    private List<CosaRevision> revision(Borrador b) {
        Map<Long, HijoVista> hijos = hijosService.vistas(b.getFamiliaId()).stream()
                .collect(Collectors.toMap(HijoVista::id, Function.identity()));
        List<HijoVista> para = b.getHijos().stream().map(hijos::get).filter(Objects::nonNull).toList();
        List<CosaRevision> r = new ArrayList<>();
        if (b.isAgenda()) {
            String hora = b.getHoraInicio() == null ? "Todo el día"
                    : b.getHoraInicio() + (b.getHoraFin() == null ? "" : " a " + b.getHoraFin());
            r.add(new CosaRevision(true, b.getTitulo(), b.getTipoAgenda().getEtiqueta(), DIA.format(b.getFecha()),
                    hora, para));
            Preparacion p = b.getPreparacion();
            if (p != null) {
                r.add(new CosaRevision(false, p.titulo(), p.tipo().getEtiqueta(),
                        "Antes del " + DIA.format(fechaLimite(b)), null, para));
            }
        } else {
            r.add(new CosaRevision(false, b.getTitulo(), b.getTipoPendiente().getEtiqueta(),
                    "Antes del " + DIA.format(b.getFecha()), null, para));
        }
        return r;
    }

    // ---------- Lo que dice la IA, comprobado ----------

    private void aplicar(Borrador b, Interpretacion i, List<HijoPistas> pistas) {
        Pregunta pregunta = b.getPregunta();
        if (!i.cosas().isEmpty()) {
            Cosa principal = i.cosas().get(0);
            boolean agenda = principal.esAgenda();
            if (b.empezado() && agenda != b.isAgenda()) {
                // Cambia de clase: lo que hubiera que preparar ya no vale.
                b.setPreparacion(null);
                b.setPreparar(null);
            }
            b.setAgenda(agenda);
            String titulo = recortar(principal.titulo(), TITULO_MAX);
            if (titulo != null) {
                b.setTitulo(titulo);
            } else if (!b.empezado()) {
                b.setTitulo(recortar(b.getFrase(), TITULO_MAX));
            }
            if (agenda) {
                b.setTipoAgenda(tipo(TipoAgenda.class, principal.tipo(), TipoAgenda.OTRO));
            } else {
                b.setTipoPendiente(tipo(TipoPendiente.class, principal.tipo(), TipoPendiente.OTRO));
                b.setPreparar(false);
                b.setPreparacion(null);
            }
            LocalDate fecha = fecha(principal.fecha());
            if (fecha != null) {
                if (fecha.isBefore(hoy())) {
                    b.setFecha(null);
                    b.setFechaPasada(true);
                } else {
                    b.setFecha(fecha);
                }
            }
            if (agenda) {
                LocalTime inicio = hora(principal.horaInicio());
                if (inicio != null) {
                    b.setHoraInicio(inicio);
                    LocalTime fin = hora(principal.horaFin());
                    b.setHoraFin(fin != null && fin.isAfter(inicio) ? fin : null);
                }
            } else {
                b.setHoraInicio(null);
                b.setHoraFin(null);
            }
            if (i.paraQuienDicho()) {
                b.setHijos(hijos(principal.hijos(), pistas));
                b.setHijosAPreguntar(false);
            }
            b.setMaterial(agenda ? List.of() : material(principal.material()));
            b.setNotas(recortar(principal.notas(), NOTAS_MAX));
            if (agenda && i.cosas().size() > 1) {
                Cosa p = i.cosas().get(1);
                String que = recortar(p.titulo(), TITULO_MAX);
                if (que != null) {
                    LocalDate limite = fecha(p.fecha());
                    b.setPreparacion(new Preparacion(que, tipo(TipoPendiente.class, p.tipo(), TipoPendiente.OTRO),
                            limite, material(p.material()), recortar(p.notas(), NOTAS_MAX)));
                    b.setPreparar(true);
                }
            }
        }
        if (b.isAgenda() && i.sinPreparar() && (pregunta == Pregunta.PREPARAR || pregunta == Pregunta.QUE_PREPARAR
                || b.getPreparacion() == null)) {
            b.setPreparar(false);
            b.setPreparacion(null);
        }
    }

    /** Fecha límite de lo que hay que preparar: la dicha, si no pasa de la cita; si no, la de la cita. */
    private static LocalDate fechaLimite(Borrador b) {
        LocalDate dicha = b.getPreparacion().fechaLimite();
        return dicha == null || b.getFecha() == null || dicha.isAfter(b.getFecha()) ? b.getFecha() : dicha;
    }

    private static List<Long> hijos(List<String> nombres, List<HijoPistas> pistas) {
        Map<String, Long> porNombre = pistas.stream()
                .collect(Collectors.toMap(h -> normal(h.nombre()), HijoPistas::id, (a, c) -> a));
        return nombres.stream().map(n -> porNombre.get(normal(n))).filter(Objects::nonNull).distinct().toList();
    }

    private static String normal(String s) {
        return Normalizer.normalize(s == null ? "" : s.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private static List<String> material(List<String> material) {
        return material.stream().map(m -> recortar(m, PendienteForm.MATERIAL_MAX)).filter(Objects::nonNull)
                .distinct().toList();
    }

    private static <E extends Enum<E>> E tipo(Class<E> clase, String nombre, E porDefecto) {
        if (nombre == null) {
            return porDefecto;
        }
        try {
            return Enum.valueOf(clase, nombre);
        } catch (IllegalArgumentException e) {
            return porDefecto;
        }
    }

    private static LocalDate fecha(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalTime hora(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return LocalTime.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static Long numero(String texto) {
        try {
            return Long.valueOf(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String recortar(String texto, int max) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String t = texto.strip();
        return t.length() > max ? t.substring(0, max).strip() : t;
    }

    // ---------- A los formularios ----------

    private static AgendaForm formularioAgenda(Borrador b) {
        AgendaForm f = new AgendaForm();
        f.setTitulo(b.empezado() ? b.getTitulo() : recortar(b.getFrase(), TITULO_MAX));
        f.setTipo(b.isAgenda() ? b.getTipoAgenda() : null);
        f.setFecha(b.getFecha());
        f.setHoraInicio(b.getHoraInicio());
        f.setHoraFin(b.getHoraFin());
        f.setNotas(b.getNotas());
        f.setHijos(b.getHijos() == null ? List.of() : b.getHijos());
        return f;
    }

    private static PendienteForm formularioPendiente(Borrador b) {
        PendienteForm f = new PendienteForm();
        f.setTitulo(b.empezado() ? b.getTitulo() : recortar(b.getFrase(), TITULO_MAX));
        f.setTipo(b.getTipoPendiente());
        f.setFechaLimite(b.getFecha());
        f.setNotas(b.getNotas());
        f.setHijos(b.getHijos() == null ? List.of() : b.getHijos());
        f.setMaterial(String.join("\n", b.getMaterial()));
        return f;
    }

    private static PendienteForm formularioPreparacion(Borrador b, LocalDate porDefecto) {
        Preparacion p = b.getPreparacion();
        PendienteForm f = new PendienteForm();
        f.setTitulo(p.titulo());
        f.setTipo(p.tipo());
        LocalDate limite = fechaLimite(b);
        f.setFechaLimite(limite == null ? porDefecto : limite);
        f.setNotas(p.notas());
        f.setHijos(b.getHijos() == null ? List.of() : b.getHijos());
        f.setMaterial(String.join("\n", p.material()));
        return f;
    }

    /** El primer error del formulario, con las mismas reglas que al enviarlo; {@code null} si no hay. */
    private <T> String errores(T form, java.util.function.Consumer<Errors> cruzadas) {
        BeanPropertyBindingResult errores = new BeanPropertyBindingResult(form, "form");
        for (ConstraintViolation<T> v : validador.validate(form)) {
            errores.reject("invalido", v.getMessage());
        }
        cruzadas.accept(errores);
        return errores.hasErrors() ? errores.getAllErrors().get(0).getDefaultMessage() : null;
    }

    private LocalDate hoy() {
        return LocalDate.now(reloj.withZone(RelojConfig.ZONA));
    }
}
