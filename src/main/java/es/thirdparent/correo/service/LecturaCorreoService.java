package es.thirdparent.correo.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.dto.ResultadoLectura;
import es.thirdparent.correo.dto.ResultadoLectura.Tipo;
import es.thirdparent.correo.model.ConexionCorreo;
import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.correo.model.EstadoConexion;
import es.thirdparent.correo.model.EstadoCorreo;
import es.thirdparent.correo.repository.ConexionCorreoRepository;
import es.thirdparent.correo.repository.CorreoLeidoRepository;

/**
 * Lee los buzones (design D8): la lectura programada y la que pide la familia. Un bloqueo por familia impide que
 * coincidan dos lecturas. Cada correo se procesa una sola vez, por su Message-ID, y en su propia transacción.
 * Los logs nunca llevan el contenido de un correo ni datos del buzón.
 */
@Service
public class LecturaCorreoService {

    private static final Logger log = LoggerFactory.getLogger(LecturaCorreoService.class);
    static final String IA_FALLA = "El servicio de IA no ha podido leer el correo.";

    private final ConexionCorreoRepository conexiones;
    private final CorreoLeidoRepository correos;
    private final FuenteCorreo fuente;
    private final ProcesadorCorreo procesador;
    private final CorreoService correoService;
    private final CorreoAjustes ajustes;
    private final TransactionTemplate transaccion;
    private final Clock reloj;
    private final TaskExecutor segundoPlano;
    private final Map<Long, ReentrantLock> bloqueos = new ConcurrentHashMap<>();

    public LecturaCorreoService(ConexionCorreoRepository conexiones, CorreoLeidoRepository correos,
            FuenteCorreo fuente, ProcesadorCorreo procesador, CorreoService correoService, CorreoAjustes ajustes,
            PlatformTransactionManager transacciones, Clock reloj,
            @Qualifier("applicationTaskExecutor") TaskExecutor segundoPlano) {
        this.conexiones = conexiones;
        this.correos = correos;
        this.fuente = fuente;
        this.procesador = procesador;
        this.correoService = correoService;
        this.ajustes = ajustes;
        this.transaccion = new TransactionTemplate(transacciones);
        this.reloj = reloj;
        this.segundoPlano = segundoPlano;
    }

    /** ¿Se está leyendo ya el buzón de la familia? */
    public boolean leyendo(Long familiaId) {
        ReentrantLock bloqueo = bloqueos.get(familiaId);
        return bloqueo != null && bloqueo.isLocked();
    }

    /**
     * Lee el buzón sin hacer esperar a la familia: con muchos correos la IA puede tardar minutos.
     *
     * @return {@code false} si ya se estaba leyendo
     */
    public boolean leerEnSegundoPlano(Long familiaId) {
        if (leyendo(familiaId)) {
            return false;
        }
        segundoPlano.execute(() -> {
            try {
                leer(familiaId);
            } catch (RuntimeException e) {
                log.warn("Ha fallado la lectura del buzón de la familia {}: {}", familiaId,
                        e.getClass().getSimpleName());
            }
        });
        return true;
    }

    /** Reintenta un correo por revisar sin hacer esperar a la familia. El correo tiene que ser suyo. */
    public void reintentarEnSegundoPlano(Long familiaId, Long correoId) {
        correos.findByIdAndFamiliaId(correoId, familiaId).orElseThrow(NoEncontradoException::new);
        segundoPlano.execute(() -> {
            try {
                reintentar(familiaId, correoId);
            } catch (RuntimeException e) {
                log.warn("Ha fallado el reintento de un correo de la familia {}: {}", familiaId,
                        e.getClass().getSimpleName());
            }
        });
    }

    /** Lee los correos nuevos de la etiqueta de la familia y reintenta los que se quedaron a medias. */
    public ResultadoLectura leer(Long familiaId) {
        if (!ajustes.activo()) {
            return ResultadoLectura.de(Tipo.SIN_CONEXION);
        }
        return conBloqueo(familiaId, () -> leerSinBloqueo(familiaId));
    }

    /** Vuelve a procesar un correo por revisar, leyéndolo otra vez del buzón. */
    public ResultadoLectura reintentar(Long familiaId, Long correoId) {
        CorreoLeido registro = correos.findByIdAndFamiliaId(correoId, familiaId)
                .orElseThrow(NoEncontradoException::new);
        if (!ajustes.activo() || registro.getEstado() != EstadoCorreo.POR_REVISAR) {
            return ResultadoLectura.de(Tipo.SIN_CONEXION);
        }
        return conBloqueo(familiaId, () -> {
            Optional<ConexionCorreo> conexion = conexiones.findByFamiliaId(familiaId)
                    .filter(ConexionCorreo::sePuedeLeer);
            if (conexion.isEmpty()) {
                return ResultadoLectura.de(Tipo.SIN_CONEXION);
            }
            ConexionCorreo c = conexion.get();
            try {
                Optional<CorreoEntrante> correo = fuente.uno(correoService.buzon(c), c.getEtiqueta(),
                        registro.getMensajeId());
                if (correo.isEmpty()) {
                    return ResultadoLectura.de(Tipo.ERROR);
                }
                guardar(registro.getId(), CorreoLeido::reintentar);
                procesarUno(familiaId, registro.getId(), correo.get());
                return new ResultadoLectura(Tipo.HECHA, 1);
            } catch (CredencialesRechazadasException e) {
                conexiones.caer(c.getId(), c.getContrasenaCifrada());
                return ResultadoLectura.de(Tipo.CAIDA);
            } catch (FuenteNoDisponibleException e) {
                log.warn("No se ha podido releer un correo de la familia {}: {}", familiaId, e.getMessage());
                return ResultadoLectura.de(Tipo.ERROR);
            }
        });
    }

    private ResultadoLectura conBloqueo(Long familiaId, java.util.function.Supplier<ResultadoLectura> trabajo) {
        ReentrantLock bloqueo = bloqueos.computeIfAbsent(familiaId, k -> new ReentrantLock());
        if (!bloqueo.tryLock()) {
            return ResultadoLectura.de(Tipo.EN_CURSO);
        }
        try {
            return trabajo.get();
        } finally {
            bloqueo.unlock();
        }
    }

    private ResultadoLectura leerSinBloqueo(Long familiaId) {
        Optional<ConexionCorreo> conexion = conexiones.findByFamiliaId(familiaId);
        if (conexion.isEmpty() || conexion.get().getEtiqueta() == null) {
            return ResultadoLectura.de(Tipo.SIN_CONEXION);
        }
        ConexionCorreo c = conexion.get();
        if (c.getEstado() == EstadoConexion.CAIDA) {
            return ResultadoLectura.de(Tipo.CAIDA);
        }
        Instant ahora = reloj.instant();
        CorreoAjustes.PrimeraLectura primera = ajustes.primeraLectura();
        Instant desde = c.getUltimaLectura() != null ? c.getUltimaLectura().minus(Duration.ofDays(1))
                : ahora.minus(Duration.ofDays(primera.diasDe(c.getDireccion())));
        Marca marca = c.getUidValidity() == null ? null : new Marca(c.getUidValidity(), c.getUltimoUid());
        Buzon buzon = correoService.buzon(c);
        try {
            Lote lote = fuente.nuevos(buzon, c.getEtiqueta(), marca, desde);
            List<CorreoEntrante> aLeer = lote.correos();
            if (marca == null) {
                // Primera lectura: solo los más recientes, para no gastar en correos viejos.
                aLeer = aLeer.stream().sorted(Comparator.comparing(CorreoEntrante::fecha).reversed())
                        .limit(primera.maximoDe(c.getDireccion()))
                        .sorted(Comparator.comparing(CorreoEntrante::fecha)).toList();
            }
            int nuevos = 0;
            Set<String> vistos = new HashSet<>();
            for (CorreoEntrante correo : aLeer) {
                vistos.add(correo.mensajeId());
                Optional<CorreoLeido> previo = correos.findByFamiliaIdAndMensajeId(familiaId, correo.mensajeId());
                if (previo.isPresent()) {
                    if (previo.get().getEstado() == EstadoCorreo.PENDIENTE) {
                        procesarUno(familiaId, previo.get().getId(), correo);
                    }
                    continue; // ya procesado: no se vuelve a crear nada
                }
                CorreoLeido registro = correos.save(new CorreoLeido(familiaId, correo.mensajeId(), correo.asunto(),
                        correo.fecha(), correo.enlace()));
                procesarUno(familiaId, registro.getId(), correo);
                nuevos++;
            }
            reintentarPendientes(familiaId, buzon, c.getEtiqueta(), vistos);
            completarRemitentes(familiaId, buzon, c.getEtiqueta());
            conexiones.avanzar(c.getId(), c.getEtiqueta(), lote.marca().uidValidity(), lote.marca().ultimoUid(),
                    ahora);
            return new ResultadoLectura(Tipo.HECHA, nuevos);
        } catch (CredencialesRechazadasException e) {
            conexiones.caer(c.getId(), c.getContrasenaCifrada());
            return ResultadoLectura.de(Tipo.CAIDA);
        } catch (FuenteNoDisponibleException e) {
            log.warn("No se ha podido leer el buzón de la familia {}: {}", familiaId, e.getMessage());
            return ResultadoLectura.de(Tipo.ERROR);
        }
    }

    /** Correos en los que falló la IA en una lectura anterior y que esta no ha vuelto a traer. */
    private void reintentarPendientes(Long familiaId, Buzon buzon, String etiqueta, Set<String> vistos) {
        List<CorreoLeido> pendientes = correos.findByFamiliaIdAndEstadoInOrderByFechaAscIdAsc(familiaId,
                List.of(EstadoCorreo.PENDIENTE));
        for (CorreoLeido p : pendientes) {
            if (vistos.contains(p.getMensajeId())) {
                continue;
            }
            Optional<CorreoEntrante> correo = fuente.uno(buzon, etiqueta, p.getMensajeId());
            if (correo.isPresent()) {
                procesarUno(familiaId, p.getId(), correo.get());
            } else {
                guardar(p.getId(), r -> r.procesado(EstadoCorreo.POR_REVISAR, List.of(),
                        List.of("El correo ya no está en la etiqueta."), reloj.instant()));
            }
        }
    }

    /**
     * Anota el remitente de los correos leídos antes de que se guardara, unos pocos en cada lectura y sin pasar por la
     * IA, para que la familia pueda crear reglas por remitente también desde ellos.
     */
    private void completarRemitentes(Long familiaId, Buzon buzon, String etiqueta) {
        for (CorreoLeido c : correos.findTop10ByFamiliaIdAndRemitenteIsNullOrderByFechaDescIdDesc(familiaId)) {
            String remitente = fuente.uno(buzon, etiqueta, c.getMensajeId()).map(CorreoEntrante::remitente)
                    .orElse(null);
            guardar(c.getId(), r -> {
                if (remitente == null) {
                    r.sinRemitente();
                } else {
                    r.anotarRemitente(remitente);
                }
            });
        }
    }

    private void procesarUno(Long familiaId, Long correoId, CorreoEntrante correo) {
        try {
            procesador.procesar(familiaId, correoId, correo);
        } catch (IaNoDisponibleException e) {
            log.warn("La IA no ha podido procesar un correo de la familia {}: {}", familiaId, e.getMessage());
            guardar(correoId, r -> r.fallo(ajustes.intentosIa(), IA_FALLA, reloj.instant()));
        }
    }

    private void guardar(Long correoId, java.util.function.Consumer<CorreoLeido> cambio) {
        transaccion.executeWithoutResult(estado -> correos.findById(correoId).ifPresent(cambio));
    }
}
