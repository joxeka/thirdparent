package es.thirdparent.correo.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * El buzón conectado de una familia, una por familia. La contraseña de aplicación se guarda cifrada y nunca sale
 * de los servicios del correo; {@link #toString()} no la muestra.
 */
@Entity
@Table(name = "correo_conexion")
public class ConexionCorreo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "familia_id", nullable = false, updatable = false)
    private Long familiaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoConexion tipo;

    @Column(nullable = false, length = 254)
    private String direccion;

    @Column(name = "contrasena_cifrada", nullable = false, length = 512)
    private String contrasenaCifrada;

    @Column(nullable = false, length = 32)
    private String sal;

    @Column(length = 200)
    private String etiqueta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoConexion estado;

    @Column(name = "uid_validity")
    private Long uidValidity;

    @Column(name = "ultimo_uid")
    private Long ultimoUid;

    @Column(name = "ultima_lectura")
    private Instant ultimaLectura;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected ConexionCorreo() {
    }

    public ConexionCorreo(Long familiaId, TipoConexion tipo, Instant creadoEn) {
        this.familiaId = familiaId;
        this.tipo = tipo;
        this.creadoEn = creadoEn;
    }

    /** Nuevos datos de acceso: la conexión vuelve a estar activa. */
    public void credenciales(String direccion, String contrasenaCifrada, String sal) {
        this.direccion = direccion;
        this.contrasenaCifrada = contrasenaCifrada;
        this.sal = sal;
        this.estado = EstadoConexion.ACTIVA;
    }

    /** Otra etiqueta: se olvida por dónde iba y se vuelven a leer los últimos días de la nueva. */
    public void elegirEtiqueta(String etiqueta) {
        if (!etiqueta.equals(this.etiqueta)) {
            this.etiqueta = etiqueta;
            this.uidValidity = null;
            this.ultimoUid = null;
            this.ultimaLectura = null;
        }
    }

    public boolean sePuedeLeer() {
        return estado == EstadoConexion.ACTIVA && etiqueta != null;
    }

    public Long getId() {
        return id;
    }

    public Long getFamiliaId() {
        return familiaId;
    }

    public TipoConexion getTipo() {
        return tipo;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getContrasenaCifrada() {
        return contrasenaCifrada;
    }

    public String getSal() {
        return sal;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public EstadoConexion getEstado() {
        return estado;
    }

    public Long getUidValidity() {
        return uidValidity;
    }

    public Long getUltimoUid() {
        return ultimoUid;
    }

    public Instant getUltimaLectura() {
        return ultimaLectura;
    }

    @Override
    public String toString() {
        return "ConexionCorreo[id=" + id + ", familiaId=" + familiaId + ", estado=" + estado + "]";
    }
}
