package es.thirdparent.correo.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.dto.AvisosCorreo;
import es.thirdparent.correo.dto.CorreoVista;
import es.thirdparent.correo.dto.EstadoBuzon;
import es.thirdparent.correo.dto.OrigenCorreo;
import es.thirdparent.correo.model.ConexionCorreo;
import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.correo.model.EstadoConexion;
import es.thirdparent.correo.model.EstadoCorreo;
import es.thirdparent.correo.model.Sugerencia;
import es.thirdparent.correo.model.TipoConexion;
import es.thirdparent.correo.repository.ConexionCorreoRepository;
import es.thirdparent.correo.repository.CorreoLeidoRepository;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.model.TipoPendiente;

/**
 * El buzón de una familia y su historial de correos. Todo método recibe la familia de la sesión y solo toca sus
 * datos. La contraseña de aplicación entra aquí, se cifra y no vuelve a salir.
 */
@Service
public class CorreoService {

    static final int HISTORIAL = 30;

    private final ConexionCorreoRepository conexiones;
    private final CorreoLeidoRepository correos;
    private final FuenteCorreo fuente;
    private final CifradoContrasenas cifrado;
    private final CorreoAjustes ajustes;
    private final Clock reloj;

    public CorreoService(ConexionCorreoRepository conexiones, CorreoLeidoRepository correos, FuenteCorreo fuente,
            CifradoContrasenas cifrado, CorreoAjustes ajustes, Clock reloj) {
        this.conexiones = conexiones;
        this.correos = correos;
        this.fuente = fuente;
        this.cifrado = cifrado;
        this.ajustes = ajustes;
        this.reloj = reloj;
    }

    /** ¿Está configurada la función en el servidor? */
    public boolean disponible() {
        return ajustes.activo();
    }

    @Transactional(readOnly = true)
    public Optional<EstadoBuzon> buzon(Long familiaId) {
        return conexiones.findByFamiliaId(familiaId).map(c -> new EstadoBuzon(c.getDireccion(), c.getEtiqueta(),
                c.getEstado() == EstadoConexion.CAIDA,
                c.getUltimaLectura() == null ? null : LocalDateTime.ofInstant(c.getUltimaLectura(), RelojConfig.ZONA)));
    }

    /**
     * Conecta el buzón, o lo vuelve a conectar con otra contraseña. Primero comprueba los datos con el proveedor:
     * si los rechaza, no se guarda nada.
     *
     * @throws CredencialesRechazadasException si el proveedor no acepta los datos
     */
    public void conectar(Long familiaId, String direccion, String contrasena) {
        String dir = direccion.strip().toLowerCase(Locale.ROOT);
        String clave = contrasena.replace(" ", ""); // Google la muestra en grupos de cuatro
        fuente.etiquetas(new Buzon(dir, clave));
        ConexionCorreo c = conexiones.findByFamiliaId(familiaId)
                .orElseGet(() -> new ConexionCorreo(familiaId, TipoConexion.IMAP_GMAIL, reloj.instant()));
        String sal = cifrado.sal();
        c.credenciales(dir, cifrado.cifrar(clave, sal), sal);
        conexiones.save(c);
    }

    /**
     * Etiquetas del buzón conectado, leídas del propio buzón.
     *
     * @throws CredencialesRechazadasException si el proveedor ya no acepta la contraseña; la conexión queda caída
     */
    public List<String> etiquetas(Long familiaId) {
        ConexionCorreo c = conexion(familiaId);
        try {
            return fuente.etiquetas(buzon(c));
        } catch (CredencialesRechazadasException e) {
            conexiones.caer(c.getId(), c.getContrasenaCifrada());
            throw e;
        }
    }

    /** Elige o cambia la etiqueta; tiene que ser una del buzón. A partir de aquí solo se lee esa. */
    public void elegirEtiqueta(Long familiaId, String etiqueta) {
        if (etiqueta == null || !etiquetas(familiaId).contains(etiqueta)) {
            throw new EtiquetaDesconocidaException();
        }
        ConexionCorreo c = conexion(familiaId);
        c.elegirEtiqueta(etiqueta);
        conexiones.save(c);
    }

    /** Borra la conexión y con ella la contraseña. El historial y lo creado se quedan. */
    @Transactional
    public void desconectar(Long familiaId) {
        conexiones.findByFamiliaId(familiaId).ifPresent(conexiones::delete);
    }

    @Transactional(readOnly = true)
    public List<CorreoVista> historial(Long familiaId) {
        return correos.findByFamiliaIdOrderByFechaDescIdDesc(familiaId, PageRequest.of(0, HISTORIAL)).stream()
                .map(CorreoService::vista).toList();
    }

    @Transactional(readOnly = true)
    public List<CorreoVista> porRevisar(Long familiaId) {
        return correos.findByFamiliaIdAndEstadoOrderByFechaDescIdDesc(familiaId, EstadoCorreo.POR_REVISAR).stream()
                .map(CorreoService::vista).toList();
    }

    /** Un correo por revisar de la familia, para verlo entero; si no es suyo o ya no está por revisar, no existe. */
    @Transactional(readOnly = true)
    public CorreoVista revision(Long familiaId, Long correoId) {
        return correos.findByIdAndFamiliaId(correoId, familiaId)
                .filter(c -> c.getEstado() == EstadoCorreo.POR_REVISAR)
                .map(CorreoService::vista)
                .orElseThrow(NoEncontradoException::new);
    }

    /** Un correo leído de la familia, en cualquier estado, para verlo entero desde el historial. */
    @Transactional(readOnly = true)
    public CorreoVista correo(Long familiaId, Long correoId) {
        return correos.findByIdAndFamiliaId(correoId, familiaId)
                .map(CorreoService::vista)
                .orElseThrow(NoEncontradoException::new);
    }

    @Transactional
    public void darPorRevisado(Long familiaId, Long correoId) {
        CorreoLeido c = correos.findByIdAndFamiliaId(correoId, familiaId).orElseThrow(NoEncontradoException::new);
        if (c.getEstado() == EstadoCorreo.POR_REVISAR) {
            c.darPorRevisado();
        }
    }

    /** De qué correo viene una cosa, si es de esta familia. */
    @Transactional(readOnly = true)
    public Optional<OrigenCorreo> origen(Long familiaId, Long correoId) {
        if (correoId == null) {
            return Optional.empty();
        }
        return correos.findByIdAndFamiliaId(correoId, familiaId).map(c -> new OrigenCorreo(c.getAsunto(),
                c.getEnlace()));
    }

    /**
     * Formulario de agenda para apuntar algo desde la revisión de un correo de la familia: con la sugerencia
     * {@code posicion} si es de agenda, o con el asunto como título si no.
     *
     * @throws NoEncontradoException si el correo no es de la familia
     */
    @Transactional(readOnly = true)
    public AgendaForm formularioAgenda(Long familiaId, Long correoId, Integer posicion) {
        CorreoLeido c = correos.findByIdAndFamiliaId(correoId, familiaId).orElseThrow(NoEncontradoException::new);
        AgendaForm f = new AgendaForm();
        Optional<Sugerencia> s = sugerencia(c, posicion).filter(Sugerencia::esAgenda);
        if (s.isEmpty()) {
            f.setTitulo(recortar(c.getAsunto(), 100));
            f.setTipo(TipoAgenda.COLE);
            return f;
        }
        Sugerencia g = s.get();
        f.setTitulo(g.titulo());
        f.setTipo(enumOr(TipoAgenda.class, g.tipo(), TipoAgenda.OTRO));
        f.setFecha(fecha(g.fecha()));
        f.setHoraInicio(hora(g.horaInicio()));
        f.setHoraFin(hora(g.horaFin()));
        f.setNotas(g.notas());
        f.setHijos(new ArrayList<>(g.hijos()));
        return f;
    }

    /**
     * Formulario de pendiente para apuntar algo desde la revisión de un correo de la familia: con la sugerencia
     * {@code posicion} si es un pendiente, o con el asunto como título si no.
     *
     * @throws NoEncontradoException si el correo no es de la familia
     */
    @Transactional(readOnly = true)
    public PendienteForm formularioPendiente(Long familiaId, Long correoId, Integer posicion) {
        CorreoLeido c = correos.findByIdAndFamiliaId(correoId, familiaId).orElseThrow(NoEncontradoException::new);
        PendienteForm f = new PendienteForm();
        Optional<Sugerencia> s = sugerencia(c, posicion).filter(g -> !g.esAgenda());
        if (s.isEmpty()) {
            f.setTitulo(recortar(c.getAsunto(), 100));
            f.setTipo(TipoPendiente.OTRO);
            return f;
        }
        Sugerencia g = s.get();
        f.setTitulo(g.titulo());
        f.setTipo(enumOr(TipoPendiente.class, g.tipo(), TipoPendiente.OTRO));
        f.setFechaLimite(fecha(g.fecha()));
        f.setNotas(g.notas());
        f.setHijos(new ArrayList<>(g.hijos()));
        f.setMaterial(String.join("\n", g.material()));
        return f;
    }

    /**
     * Se ha apuntado algo desde la revisión del correo: lo suma a lo creado y, si venía de una sugerencia, la marca
     * para no volver a ofrecerla.
     *
     * @throws NoEncontradoException si el correo no es de la familia
     */
    @Transactional
    public void apuntadoDesdeRevision(Long familiaId, Long correoId, Integer posicion, String linea) {
        CorreoLeido c = correos.findByIdAndFamiliaId(correoId, familiaId).orElseThrow(NoEncontradoException::new);
        c.apuntadoDesdeRevision(posicion, linea);
    }

    private static Optional<Sugerencia> sugerencia(CorreoLeido c, Integer posicion) {
        List<Sugerencia> lista = c.listaSugerencias();
        if (posicion == null || posicion < 0 || posicion >= lista.size() || lista.get(posicion).apuntada()) {
            return Optional.empty();
        }
        return Optional.of(lista.get(posicion));
    }

    private static <E extends Enum<E>> E enumOr(Class<E> tipo, String nombre, E porDefecto) {
        try {
            return Enum.valueOf(tipo, nombre);
        } catch (IllegalArgumentException | NullPointerException e) {
            return porDefecto;
        }
    }

    private static LocalDate fecha(String texto) {
        try {
            return texto == null ? null : LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalTime hora(String texto) {
        try {
            return texto == null ? null : LocalTime.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String recortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }

    /** Avisos para el panel. Sin la función configurada, ninguno. */
    @Transactional(readOnly = true)
    public AvisosCorreo avisos(Long familiaId) {
        if (!disponible()) {
            return AvisosCorreo.NINGUNO;
        }
        boolean caida = conexiones.findByFamiliaId(familiaId)
                .map(c -> c.getEstado() == EstadoConexion.CAIDA).orElse(false);
        return new AvisosCorreo(correos.countByFamiliaIdAndEstado(familiaId, EstadoCorreo.POR_REVISAR), caida);
    }

    private ConexionCorreo conexion(Long familiaId) {
        return conexiones.findByFamiliaId(familiaId).orElseThrow(NoEncontradoException::new);
    }

    Buzon buzon(ConexionCorreo c) {
        return new Buzon(c.getDireccion(), cifrado.descifrar(c.getContrasenaCifrada(), c.getSal()));
    }

    private static CorreoVista vista(CorreoLeido c) {
        return new CorreoVista(c.getId(), c.getAsunto(), LocalDateTime.ofInstant(c.getFecha(), RelojConfig.ZONA),
                c.getEnlace(), c.getEstado(), c.lineasCreado(), c.lineasMotivos(), sugerencias(c), c.getRemitente());
    }

    private static List<CorreoVista.SugerenciaVista> sugerencias(CorreoLeido c) {
        if (c.getEstado() != EstadoCorreo.POR_REVISAR) {
            return List.of();
        }
        List<Sugerencia> lista = c.listaSugerencias();
        List<CorreoVista.SugerenciaVista> vistas = new ArrayList<>();
        for (int i = 0; i < lista.size(); i++) {
            if (!lista.get(i).apuntada()) {
                vistas.add(new CorreoVista.SugerenciaVista(i, lista.get(i).esAgenda(), lista.get(i).titulo()));
            }
        }
        return vistas;
    }
}
