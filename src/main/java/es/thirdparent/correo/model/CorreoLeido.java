package es.thirdparent.correo.model;

import java.time.Instant;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Un correo del historial. Solo se guardan su identificador, asunto, fecha y enlace, más lo que se apuntó de él;
 * nunca el cuerpo ni los adjuntos.
 */
@Entity
@Table(name = "correo_leido")
public class CorreoLeido {

    public static final int ASUNTO_MAX = 300;
    private static final int SUGERENCIAS_MAX = 4000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "familia_id", nullable = false, updatable = false)
    private Long familiaId;

    @Column(name = "mensaje_id", nullable = false, updatable = false, length = 500)
    private String mensajeId;

    @Column(nullable = false, length = ASUNTO_MAX)
    private String asunto;

    @Column(nullable = false)
    private Instant fecha;

    @Column(length = 500)
    private String enlace;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCorreo estado;

    @Column(length = 1000)
    private String creado;

    @Column(length = 2000)
    private String motivos;

    @Column(length = SUGERENCIAS_MAX)
    private String sugerencias;

    @Column(nullable = false)
    private int intentos;

    @Column(length = 320)
    private String remitente;

    @Column(name = "procesado_en")
    private Instant procesadoEn;

    protected CorreoLeido() {
    }

    public CorreoLeido(Long familiaId, String mensajeId, String asunto, Instant fecha, String enlace) {
        this.familiaId = familiaId;
        this.mensajeId = mensajeId;
        this.asunto = recortar(asunto == null || asunto.isBlank() ? "(sin asunto)" : asunto.strip(), ASUNTO_MAX);
        this.fecha = fecha;
        this.enlace = enlace == null ? null : recortar(enlace, 500);
        this.estado = EstadoCorreo.PENDIENTE;
    }

    /** Quién lo envía; se anota al procesarlo, también en los correos leídos antes de guardarse el remitente. */
    public void anotarRemitente(String remitente) {
        if (remitente != null) {
            this.remitente = remitente;
        }
    }

    /** No se ha podido saber quién lo envía: no se vuelve a buscar. */
    public void sinRemitente() {
        if (remitente == null) {
            remitente = "";
        }
    }

    /** Quién lo envía, o {@code null} si no se sabe. */
    public String getRemitente() {
        return remitente == null || remitente.isEmpty() ? null : remitente;
    }

    /** Resultado de procesarlo. */
    public void procesado(EstadoCorreo estado, List<String> creado, List<String> motivos, Instant cuando) {
        procesado(estado, creado, motivos, List.of(), cuando);
    }

    /** Resultado de procesarlo, con lo que no se pudo apuntar solo. */
    public void procesado(EstadoCorreo estado, List<String> creado, List<String> motivos,
            List<Sugerencia> sugerencias, Instant cuando) {
        this.estado = estado;
        this.sugerencias = Sugerencia.aJson(sugerencias, SUGERENCIAS_MAX);
        this.creado = unir(creado, 1000);
        this.motivos = unir(motivos, 2000);
        this.procesadoEn = cuando;
    }

    /** La IA falló: suma un intento y, si se agotaron, queda por revisar. */
    public void fallo(int intentosMaximos, String motivo, Instant cuando) {
        intentos++;
        if (intentos >= intentosMaximos) {
            procesado(EstadoCorreo.POR_REVISAR, List.of(), List.of(motivo), cuando);
        }
    }

    /** Se vuelve a intentar desde cero. */
    public void reintentar() {
        this.estado = EstadoCorreo.PENDIENTE;
        this.intentos = 0;
    }

    public void darPorRevisado() {
        this.estado = EstadoCorreo.REVISADO;
        this.sugerencias = null;
    }

    public List<Sugerencia> listaSugerencias() {
        return Sugerencia.deJson(sugerencias);
    }

    /**
     * La familia ha apuntado la sugerencia {@code posicion} desde la revisión: queda marcada y se suma a lo creado.
     * Con {@code posicion} nula o desconocida solo se suma a lo creado.
     */
    public void apuntadoDesdeRevision(Integer posicion, String linea) {
        List<Sugerencia> lista = new java.util.ArrayList<>(listaSugerencias());
        if (posicion != null && posicion >= 0 && posicion < lista.size()) {
            lista.set(posicion, lista.get(posicion).marcarApuntada());
            this.sugerencias = Sugerencia.aJson(lista, SUGERENCIAS_MAX);
        }
        List<String> lineas = new java.util.ArrayList<>(lineasCreado());
        lineas.add(linea);
        this.creado = unir(lineas, 1000);
    }

    public List<String> lineasCreado() {
        return creado == null ? List.of() : creado.lines().toList();
    }

    public List<String> lineasMotivos() {
        return motivos == null ? List.of() : motivos.lines().toList();
    }

    private static String unir(List<String> lineas, int max) {
        if (lineas.isEmpty()) {
            return null;
        }
        return recortar(String.join("\n", lineas.stream().map(l -> l.replace('\n', ' ')).toList()), max);
    }

    private static String recortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }

    public Long getId() {
        return id;
    }

    public Long getFamiliaId() {
        return familiaId;
    }

    public String getMensajeId() {
        return mensajeId;
    }

    public String getAsunto() {
        return asunto;
    }

    public Instant getFecha() {
        return fecha;
    }

    public String getEnlace() {
        return enlace;
    }

    public EstadoCorreo getEstado() {
        return estado;
    }

    public int getIntentos() {
        return intentos;
    }

    public Instant getProcesadoEn() {
        return procesadoEn;
    }
}
