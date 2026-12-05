package es.thirdparent.pendientes.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Cuánto falta para una fecha, en palabras y en urgencia, y cómo se nombra un intervalo de días. */
public final class Plazos {

    private static final Locale ES = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("d 'de' MMMM", ES);

    /** Lo urgente que es una fecha, para el color de lo que falta. */
    public enum Urgencia {
        VENCIDO, HOY, PRONTO, NORMAL
    }

    private Plazos() {
    }

    /** Lo que falta para una fecha, en palabras: «hace 3 días», «ayer», «hoy», «mañana», «en 4 días». */
    public static String falta(LocalDate hoy, LocalDate fecha) {
        long dias = ChronoUnit.DAYS.between(hoy, fecha);
        if (dias < -1) {
            return "hace " + -dias + " días";
        }
        if (dias == -1) {
            return "ayer";
        }
        if (dias == 0) {
            return "hoy";
        }
        if (dias == 1) {
            return "mañana";
        }
        return "en " + dias + " días";
    }

    public static Urgencia urgencia(LocalDate hoy, LocalDate fecha) {
        long dias = ChronoUnit.DAYS.between(hoy, fecha);
        if (dias < 0) {
            return Urgencia.VENCIDO;
        }
        if (dias == 0) {
            return Urgencia.HOY;
        }
        return dias <= 2 ? Urgencia.PRONTO : Urgencia.NORMAL;
    }

    /** «el 14 de diciembre», «del 15 al 20 de diciembre», «del 28 de diciembre al 3 de enero». */
    public static String desdeHasta(LocalDate desde, LocalDate hasta) {
        if (desde.equals(hasta)) {
            return "el " + DIA_MES.format(desde);
        }
        String inicio = desde.getMonth() == hasta.getMonth() ? String.valueOf(desde.getDayOfMonth())
                : DIA_MES.format(desde);
        return "del " + inicio + " al " + DIA_MES.format(hasta);
    }
}
