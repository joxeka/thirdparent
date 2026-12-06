package es.thirdparent.correo.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.pendientes.dto.PendienteVista;

/**
 * Lo que la familia ya tiene apuntado de hoy en adelante, tal como se envía a la IA para que diga si una cosa del
 * correo es nueva, ya estaba, cambia o se cancela (spec correo-del-cole, «Lo ya apuntado que se envía»). Cada cosa
 * lleva una referencia por posición ({@code A1}, {@code P1}…): los identificadores no salen del servidor.
 */
final class YaApuntado {

    /** Días por delante de hoy que se envían. */
    static final int DIAS = 120;
    static final int MAX_AGENDA = 60;
    static final int MAX_PENDIENTES = 40;

    /** Una cosa ya apuntada; {@code fecha} es la de la cosa, la fecha límite o, en una serie, su próximo día. */
    record Apuntada(String referencia, boolean agenda, Long id, boolean serie, LocalDate fecha, String titulo) {
    }

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);

    private final Map<String, Apuntada> porReferencia = new LinkedHashMap<>();
    private final List<String> lineas = new ArrayList<>();

    private YaApuntado() {
    }

    /**
     * @param ocurrencias de la agenda en el plazo, ordenadas; una serie solo cuenta la primera vez
     * @param sinHacer pendientes sin hacer; solo cuentan los de fecha límite en el plazo
     */
    static YaApuntado de(LocalDate hoy, List<Ocurrencia> ocurrencias, List<PendienteVista> sinHacer) {
        YaApuntado y = new YaApuntado();
        LocalDate hasta = hoy.plusDays(DIAS);
        Set<Long> vistas = new HashSet<>();
        for (Ocurrencia o : ocurrencias) {
            if (y.porReferencia.size() >= MAX_AGENDA) {
                break;
            }
            if (o.fecha().isBefore(hoy) || o.fecha().isAfter(hasta) || !vistas.add(o.id())) {
                continue;
            }
            Apuntada a = new Apuntada("A" + (vistas.size()), true, o.id(), o.repetida(), o.fecha(), o.titulo());
            y.porReferencia.put(a.referencia(), a);
            y.lineas.add(String.join(" | ", a.referencia(), "agenda", o.tipo().name(),
                    o.repetida() ? "se repite, la próxima vez el " + o.fecha() : o.fecha().toString(),
                    horas(o.horaInicio(), o.horaFin()), limpio(o.titulo()), hijos(o.hijos())));
        }
        int n = 0;
        for (PendienteVista p : sinHacer) {
            if (n >= MAX_PENDIENTES) {
                break;
            }
            if (p.fechaLimite().isBefore(hoy) || p.fechaLimite().isAfter(hasta)) {
                continue;
            }
            n++;
            Apuntada a = new Apuntada("P" + n, false, p.id(), false, p.fechaLimite(), p.titulo());
            y.porReferencia.put(a.referencia(), a);
            y.lineas.add(String.join(" | ", a.referencia(), "pendiente", p.tipo().name(),
                    "antes del " + p.fechaLimite(), "-", limpio(p.titulo()), hijos(p.hijos())));
        }
        return y;
    }

    /** Una línea por cosa, para la petición a la IA. */
    List<String> lineas() {
        return List.copyOf(lineas);
    }

    /**
     * Lo ya apuntado a lo que se refiere una cosa del correo, o {@code null} si es nueva o la referencia no vale
     * (no existe o es de otra clase).
     */
    Apuntada de(Extraccion.Cosa cosa) {
        if (Extraccion.Cosa.NUEVA.equals(cosa.decision()) || cosa.apuntada() == null) {
            return null;
        }
        Apuntada a = porReferencia.get(cosa.apuntada().strip().toUpperCase(Locale.ROOT));
        return a == null || a.agenda() != cosa.esAgenda() ? null : a;
    }

    private static String horas(LocalTime inicio, LocalTime fin) {
        if (inicio == null) {
            return "todo el día";
        }
        return fin == null ? HORA.format(inicio) : HORA.format(inicio) + "-" + HORA.format(fin);
    }

    private static String hijos(List<HijoVista> hijos) {
        return hijos.isEmpty() ? "toda la familia"
                : hijos.stream().map(HijoVista::nombre).collect(Collectors.joining(", "));
    }

    /** Sin saltos de línea ni separadores, para que cada cosa ocupe una línea. */
    private static String limpio(String titulo) {
        return titulo == null ? "" : titulo.replaceAll("[\\r\\n|]+", " ").strip();
    }
}
