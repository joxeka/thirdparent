package es.thirdparent.common.web;

import java.time.LocalDate;

/** La agenda enseña unos días a partir de una fecha; tras apuntar algo, se vuelve a donde se ve. */
public final class RutaAgenda {

    /** Días que enseña la agenda de una vez. */
    public static final int DIAS = 10;

    private RutaAgenda() {
    }

    /** La agenda desde hoy si la fecha cae en sus días; si no, desde esa fecha. */
    public static String para(LocalDate fecha, LocalDate hoy) {
        if (fecha == null || (!fecha.isBefore(hoy) && fecha.isBefore(hoy.plusDays(DIAS)))) {
            return "/familia";
        }
        return "/familia?desde=" + fecha;
    }

    /** Igual, salvo que un pendiente vencido sale en la agenda de hoy, con lo que se quedó sin preparar. */
    public static String paraPendiente(LocalDate fechaLimite, LocalDate hoy) {
        return fechaLimite != null && fechaLimite.isBefore(hoy) ? "/familia" : para(fechaLimite, hoy);
    }
}
