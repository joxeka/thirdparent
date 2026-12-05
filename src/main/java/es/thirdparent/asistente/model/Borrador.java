package es.thirdparent.asistente.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.pendientes.model.TipoPendiente;

/**
 * Lo que el asistente lleva entendido. Vive solo en la sesión de quien habla y nunca se guarda en la base de datos.
 * Una cosa de la agenda puede llevar lo que hay que preparar para ella; un pendiente va solo.
 */
public class Borrador implements Serializable {

    private final Long familiaId;
    private String frase;
    private boolean agenda = true;
    private String titulo;
    private TipoAgenda tipoAgenda;
    private TipoPendiente tipoPendiente;
    private LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    /** {@code null} mientras no se sepa para quién es; vacía, de toda la familia. */
    private List<Long> hijos;
    private List<String> material = new ArrayList<>();
    private String notas;
    /** {@code null} mientras no se sepa; solo tiene sentido en una cosa de la agenda. */
    private Boolean preparar;
    private Preparacion preparacion;
    private boolean horaPreguntada;
    private boolean quePrepararPreguntado;
    private boolean hijosAPreguntar;
    private boolean fechaPasada;
    private Pregunta pregunta;
    private boolean enRevision;

    public Borrador(Long familiaId) {
        this.familiaId = familiaId;
    }

    /** ¿Ya hay algo entendido? */
    public boolean empezado() {
        return titulo != null;
    }

    public Long getFamiliaId() {
        return familiaId;
    }

    public String getFrase() {
        return frase;
    }

    public void setFrase(String frase) {
        this.frase = frase;
    }

    public boolean isAgenda() {
        return agenda;
    }

    public void setAgenda(boolean agenda) {
        this.agenda = agenda;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public TipoAgenda getTipoAgenda() {
        return tipoAgenda;
    }

    public void setTipoAgenda(TipoAgenda tipoAgenda) {
        this.tipoAgenda = tipoAgenda;
    }

    public TipoPendiente getTipoPendiente() {
        return tipoPendiente;
    }

    public void setTipoPendiente(TipoPendiente tipoPendiente) {
        this.tipoPendiente = tipoPendiente;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public List<Long> getHijos() {
        return hijos;
    }

    public void setHijos(List<Long> hijos) {
        this.hijos = hijos == null ? null : new ArrayList<>(hijos);
    }

    public List<String> getMaterial() {
        return material;
    }

    public void setMaterial(List<String> material) {
        this.material = material == null ? new ArrayList<>() : new ArrayList<>(material);
    }

    public String getNotas() {
        return notas;
    }

    public void setNotas(String notas) {
        this.notas = notas;
    }

    public Boolean getPreparar() {
        return preparar;
    }

    public void setPreparar(Boolean preparar) {
        this.preparar = preparar;
    }

    public Preparacion getPreparacion() {
        return preparacion;
    }

    public void setPreparacion(Preparacion preparacion) {
        this.preparacion = preparacion;
    }

    public boolean isHoraPreguntada() {
        return horaPreguntada;
    }

    public void setHoraPreguntada(boolean horaPreguntada) {
        this.horaPreguntada = horaPreguntada;
    }

    public boolean isQuePrepararPreguntado() {
        return quePrepararPreguntado;
    }

    public void setQuePrepararPreguntado(boolean quePrepararPreguntado) {
        this.quePrepararPreguntado = quePrepararPreguntado;
    }

    public boolean isHijosAPreguntar() {
        return hijosAPreguntar;
    }

    public void setHijosAPreguntar(boolean hijosAPreguntar) {
        this.hijosAPreguntar = hijosAPreguntar;
    }

    public boolean isFechaPasada() {
        return fechaPasada;
    }

    public void setFechaPasada(boolean fechaPasada) {
        this.fechaPasada = fechaPasada;
    }

    public Pregunta getPregunta() {
        return pregunta;
    }

    public void setPregunta(Pregunta pregunta) {
        this.pregunta = pregunta;
    }

    public boolean isEnRevision() {
        return enRevision;
    }

    public void setEnRevision(boolean enRevision) {
        this.enRevision = enRevision;
    }
}
