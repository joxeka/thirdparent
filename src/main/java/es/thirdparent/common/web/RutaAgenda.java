package es.thirdparent.common.web;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/** El inicio enseña la agenda de una semana; tras apuntar algo, se vuelve a donde se ve. */
public final class RutaAgenda {

    private RutaAgenda() {
    }

    public static boolean mismaSemana(LocalDate una, LocalDate otra) {
        return una.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .equals(otra.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
    }

    /** El inicio en la semana de hoy si la fecha cae en ella; si no, en la semana de esa fecha. */
    public static String para(LocalDate fecha, LocalDate hoy) {
        if (fecha == null || mismaSemana(fecha, hoy)) {
            return "/familia";
        }
        return "/familia?desde=" + fecha;
    }

    /** Lo que hay que preparar sale entero arriba del inicio, así que un pendiente siempre vuelve al inicio. */
    public static String paraPendiente(LocalDate fechaLimite, LocalDate hoy) {
        return "/familia";
    }
}
