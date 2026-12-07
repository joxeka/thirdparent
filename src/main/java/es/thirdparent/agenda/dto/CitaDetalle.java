package es.thirdparent.agenda.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.dto.Rayas;

/** Una cosa de la agenda para enseñarla en su ventana de detalle. {@code dias} va vacío si no se repite. */
public record CitaDetalle(Long id, String titulo, TipoAgenda tipo, LocalDate fecha, LocalTime horaInicio,
        LocalTime horaFin, String notas, boolean importante, List<DayOfWeek> dias, LocalDate fechaFin,
        List<HijoVista> hijos) {

    private static final Locale ES = Locale.forLanguageTag("es-ES");

    public boolean repite() {
        return !dias.isEmpty();
    }

    public boolean deTodoElDia() {
        return horaInicio == null;
    }

    public boolean tieneNotas() {
        return notas != null && !notas.isBlank();
    }

    /** «Cada martes y jueves». */
    public String cadaCuando() {
        List<String> nombres = dias.stream().map(d -> d.getDisplayName(TextStyle.FULL_STANDALONE, ES)).toList();
        if (nombres.size() == 1) {
            return "Cada " + nombres.get(0);
        }
        return "Cada " + String.join(", ", nombres.subList(0, nombres.size() - 1)) + " y "
                + nombres.get(nombres.size() - 1);
    }

    /** Lo que falta hasta un día, en palabras: «hoy», «mañana», «dentro de 4 días», «ayer», «hace 3 días». */
    public String cuando(LocalDate hoy, LocalDate dia) {
        long n = ChronoUnit.DAYS.between(hoy, dia);
        if (n == 0) {
            return "hoy";
        }
        if (n == 1) {
            return "mañana";
        }
        if (n == -1) {
            return "ayer";
        }
        return n > 0 ? "dentro de " + n + " días" : "hace " + -n + " días";
    }

    /** El borde en rayas con los colores de todos, si es de varios hijos. */
    public String rayas() {
        return Rayas.de(hijos);
    }
}
