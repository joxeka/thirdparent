package es.thirdparent.familia.dto;

import java.time.LocalDate;
import java.util.List;

import es.thirdparent.comedor.dto.ComidaDelDia;
import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.dto.Plazos;

/** La agenda de una semana, de lunes a domingo, como calendario: las citas de cada día y lo que comen en el cole. */
public record Semana(LocalDate lunes, List<Dia> dias) {

    /**
     * Un día del calendario.
     *
     * @param comida lo que comen en el cole, o {@code null}
     */
    public record Dia(LocalDate fecha, List<Evento> eventos, ComidaDelDia comida) {

        public boolean vacio() {
            return eventos.isEmpty() && comida == null;
        }
    }

    /**
     * Una cosa de la agenda en su día, con lo que hay que preparar para ella.
     *
     * @param pendientes pendientes sin hacer ligados a ella, por fecha límite
     */
    public record Evento(Ocurrencia cosa, List<PendienteVista> pendientes) {

        public int preparar() {
            return pendientes.size();
        }

        /** Si alguno de sus pendientes ya está vencido. */
        public boolean sinPreparar() {
            return pendientes.stream().anyMatch(PendienteVista::vencido);
        }
    }

    public LocalDate domingo() {
        return lunes.plusDays(6);
    }

    public boolean contiene(LocalDate dia) {
        return !dia.isBefore(lunes) && !dia.isAfter(domingo());
    }

    /** «del 7 al 13 de diciembre». */
    public String nombre() {
        return Plazos.desdeHasta(lunes, domingo());
    }

    public int citas() {
        return dias.stream().mapToInt(d -> d.eventos().size()).sum();
    }
}
