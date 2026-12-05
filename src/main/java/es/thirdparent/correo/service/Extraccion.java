package es.thirdparent.correo.service;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Lo que la IA ha sacado de un correo, tal como lo devuelve. Las fechas y horas llegan como texto y se comprueban
 * al crear.
 */
public record Extraccion(List<Cosa> cosas, @JsonProperty("por_revisar") List<String> porRevisar,
        @JsonProperty("nada_que_apuntar") boolean nadaQueApuntar, Menu menu) {

    public Extraccion {
        cosas = cosas == null ? List.of() : cosas;
        porRevisar = porRevisar == null ? List.of() : porRevisar;
    }

    /** Sin menú del comedor. */
    public Extraccion(List<Cosa> cosas, List<String> porRevisar, boolean nadaQueApuntar) {
        this(cosas, porRevisar, nadaQueApuntar, null);
    }

    /**
     * El menú del comedor que trae el correo, si trae alguno.
     *
     * @param nombre el que le da el cole si distingue varios menús, o {@code null}
     * @param cambioPuntual si solo cambia algunos días de un menú ya enviado
     */
    public record Menu(String nombre, @JsonProperty("cambio_puntual") boolean cambioPuntual, List<DiaMenu> dias) {

        public Menu {
            dias = dias == null ? List.of() : dias;
        }
    }

    /** Los platos de un día del menú; la fecha llega en ISO y se comprueba al guardar. */
    public record DiaMenu(String fecha, String primero, String segundo, String postre) {
    }

    /**
     * Una cosa que apuntar.
     *
     * @param clase {@code agenda} o {@code pendiente}
     * @param fecha fecha de la cosa o fecha límite del pendiente, en ISO; {@code null} si no se sabe
     * @param ligadaA posición, en {@code cosas}, de la cosa de la agenda a la que pertenece un pendiente
     */
    public record Cosa(String clase, String titulo, String tipo, String fecha,
            @JsonProperty("hora_inicio") String horaInicio, @JsonProperty("hora_fin") String horaFin,
            List<String> hijos, List<String> material, @JsonProperty("ligada_a") Integer ligadaA, String notas) {

        public Cosa {
            hijos = hijos == null ? List.of() : hijos;
            material = material == null ? List.of() : material;
        }

        public boolean esAgenda() {
            return "agenda".equals(clase);
        }
    }
}
