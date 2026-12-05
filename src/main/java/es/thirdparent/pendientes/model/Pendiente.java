package es.thirdparent.pendientes.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import es.thirdparent.hijos.model.Hijo;

/** Algo que hay que hacer antes de una fecha límite, con su lista de material opcional. Sin hijos, es de la familia. */
@Entity
@Table(name = "pendiente")
public class Pendiente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "familia_id", nullable = false, updatable = false)
    private Long familiaId;

    @Column(nullable = false, length = 100)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoPendiente tipo;

    @Column(name = "fecha_limite", nullable = false)
    private LocalDate fechaLimite;

    @Column(length = 1000)
    private String notas;

    @Column(nullable = false)
    private boolean hecho;

    @Column(nullable = false)
    private boolean importante;

    /** Cosa de la agenda a la que pertenece; la base de datos lo deja a nulo si esa cosa se borra. */
    @Column(name = "agenda_id")
    private Long agendaId;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    /** Correo del que se creó, si vino de uno. Editar la cosa no lo cambia. */
    @Column(name = "correo_id", updatable = false)
    private Long correoId;

    @ManyToMany
    @JoinTable(name = "pendiente_hijo", joinColumns = @JoinColumn(name = "pendiente_id"),
            inverseJoinColumns = @JoinColumn(name = "hijo_id"))
    private Set<Hijo> hijos = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "pendiente_material", joinColumns = @JoinColumn(name = "pendiente_id"))
    @OrderColumn(name = "orden")
    private List<Material> materiales = new ArrayList<>();

    protected Pendiente() {
    }

    public Pendiente(Long familiaId, Instant creadoEn) {
        this.familiaId = familiaId;
        this.creadoEn = creadoEn;
    }

    /**
     * Actualiza los datos. La lista de material se sustituye por la nueva, conservando como comprado lo que ya lo
     * estaba con el mismo texto.
     */
    public void actualizar(String titulo, TipoPendiente tipo, LocalDate fechaLimite, String notas, Long agendaId,
            Set<Hijo> hijos, List<String> material) {
        this.titulo = titulo;
        this.tipo = tipo;
        this.fechaLimite = fechaLimite;
        this.notas = notas;
        this.agendaId = agendaId;
        this.hijos.clear();
        this.hijos.addAll(hijos);
        Map<String, Boolean> comprados = materiales.stream()
                .collect(Collectors.toMap(Material::getTexto, Material::isComprado, (a, b) -> a || b));
        this.materiales.clear();
        material.stream()
                .collect(Collectors.toMap(Function.identity(), t -> comprados.getOrDefault(t, false),
                        (a, b) -> a, java.util.LinkedHashMap::new))
                .forEach((texto, comprado) -> this.materiales.add(new Material(texto, comprado)));
    }

    public void alternarHecho() {
        hecho = !hecho;
    }

    public void alternarImportante() {
        importante = !importante;
    }

    /** Marca o desmarca como importante, desde el formulario. */
    public void marcarImportante(boolean importante) {
        this.importante = importante;
    }

    /** Marca o desmarca como comprado el elemento en esa posición; fuera de rango no hace nada. */
    public void alternarMaterial(int posicion) {
        if (posicion >= 0 && posicion < materiales.size()) {
            materiales.get(posicion).alternar();
        }
    }

    /** Marca que se creó a partir de un correo; solo antes de guardarla por primera vez. */
    public void venirDeCorreo(Long correoId) {
        this.correoId = correoId;
    }

    public Long getCorreoId() {
        return correoId;
    }

    public Long getId() {
        return id;
    }

    public Long getFamiliaId() {
        return familiaId;
    }

    public String getTitulo() {
        return titulo;
    }

    public TipoPendiente getTipo() {
        return tipo;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public String getNotas() {
        return notas;
    }

    public boolean isHecho() {
        return hecho;
    }

    public boolean isImportante() {
        return importante;
    }

    public Long getAgendaId() {
        return agendaId;
    }

    public Set<Hijo> getHijos() {
        return hijos;
    }

    public List<Material> getMateriales() {
        return materiales;
    }
}
