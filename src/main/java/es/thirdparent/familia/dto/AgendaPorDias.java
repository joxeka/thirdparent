package es.thirdparent.familia.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.comedor.dto.ComidaDelDia;
import es.thirdparent.pendientes.dto.PendienteVista;
import es.thirdparent.pendientes.dto.Plazos;
import es.thirdparent.pendientes.dto.Plazos.Urgencia;

/**
 * La agenda por días: lo que pasa (cosas de la agenda) y lo que hay que preparar (pendientes, por su fecha límite), en
 * dos carriles, durante unos días seguidos. Si empieza hoy, lo que se quedó sin preparar va primero. Los días se
 * agrupan en tramos (hoy, esta semana, la semana que viene y, después, cada semana) y los días vacíos no salen.
 *
 * @param masAdelante pendientes sin hacer con fecha límite posterior al último día
 * @param prisa si empieza hoy, lo que corre prisa: pendientes sin hacer vencidos o que vencen pronto, primero lo que
 *            vence antes y, el mismo día, lo importante
 */
public record AgendaPorDias(LocalDate desde, LocalDate hasta, Que que, List<Tramo> tramos,
        List<PendienteVista> hechos, int masAdelante, List<PendienteVista> prisa) {

    /** Qué carriles se ven. */
    public enum Que {
        TODO, PASA, PREPARAR;

        public String param() {
            return name().toLowerCase();
        }

        public boolean pasa() {
            return this != PREPARAR;
        }

        public boolean preparar() {
            return this != PASA;
        }

        /** Lo que llega en la URL; cualquier otra cosa es «todo». */
        public static Que de(String valor) {
            for (Que q : values()) {
                if (q.param().equals(valor)) {
                    return q;
                }
            }
            return TODO;
        }
    }

    /** Un tramo de días, con cuántas cosas tiene para el resumen. */
    public record Tramo(String clave, String titulo, String detalle, List<Dia> dias) {

        public int total() {
            return dias.stream().mapToInt(d -> d.eventos().size() + d.tareas().size()).sum();
        }

        /** Cómo se nombra en el resumen, detrás del número: «2 hoy», «5 esta semana». */
        public String resumen() {
            return switch (clave) {
                case "vencidos" -> "sin preparar a tiempo";
                case "hoy" -> "hoy";
                case "semana" -> "esta semana";
                case "siguiente" -> "la semana que viene";
                default -> detalle;
            };
        }
    }

    /**
     * Un día con sus dos carriles.
     *
     * @param comida lo que comen en el cole, o {@code null}; va primero en lo que pasa y no cuenta en el resumen
     */
    public record Dia(LocalDate fecha, String falta, Urgencia urgencia, List<Evento> eventos,
            List<PendienteVista> tareas, ComidaDelDia comida) {

        public Dia(LocalDate fecha, String falta, Urgencia urgencia, List<Evento> eventos,
                List<PendienteVista> tareas) {
            this(fecha, falta, urgencia, eventos, tareas, null);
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

    public boolean empiezaHoy(LocalDate hoy) {
        return desde.equals(hoy);
    }

    public boolean vacia() {
        return tramos.isEmpty();
    }

    /**
     * @param cosas lo de la agenda entre {@code desde} y {@code hasta}, ya filtrado
     * @param tareas pendientes sin hacer, ya filtrados, por fecha límite
     * @param ligados todos los pendientes sin hacer, para enseñar los de cada cosa de la agenda
     * @param hechos pendientes hechos de esos días
     */
    public static AgendaPorDias componer(LocalDate hoy, LocalDate desde, int dias, Que que, List<Ocurrencia> cosas,
            List<PendienteVista> tareas, List<PendienteVista> ligados, List<PendienteVista> hechos) {
        return componer(hoy, desde, dias, que, cosas, tareas, ligados, hechos, Map.of());
    }

    /** @param comidas lo que comen en el cole cada día, ya filtrado */
    public static AgendaPorDias componer(LocalDate hoy, LocalDate desde, int dias, Que que, List<Ocurrencia> cosas,
            List<PendienteVista> tareas, List<PendienteVista> ligados, List<PendienteVista> hechos,
            Map<LocalDate, ComidaDelDia> comidas) {
        LocalDate hasta = desde.plusDays(dias - 1L);
        Map<Long, List<PendienteVista>> preparar = new HashMap<>();
        ligados.stream().filter(p -> p.agendaId() != null)
                .forEach(p -> preparar.computeIfAbsent(p.agendaId(), id -> new ArrayList<>()).add(p));

        List<Tramo> tramos = new ArrayList<>();
        if (desde.equals(hoy) && que.preparar()) {
            Map<LocalDate, List<PendienteVista>> vencidos = new LinkedHashMap<>();
            tareas.stream().filter(p -> p.fechaLimite().isBefore(hoy))
                    .forEach(p -> vencidos.computeIfAbsent(p.fechaLimite(), f -> new ArrayList<>()).add(p));
            List<Dia> diasVencidos = vencidos.entrySet().stream().map(e -> new Dia(e.getKey(),
                    Plazos.falta(hoy, e.getKey()), Urgencia.VENCIDO, List.of(), List.copyOf(e.getValue())))
                    .toList();
            if (!diasVencidos.isEmpty()) {
                tramos.add(new Tramo("vencidos", "Sin preparar a tiempo", null, diasVencidos));
            }
        }

        Map<String, Tramo> porClave = new LinkedHashMap<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            LocalDate dia = d;
            List<Evento> eventos = que.pasa() ? cosas.stream().filter(o -> o.fecha().equals(dia))
                    .map(o -> new Evento(o, List.copyOf(preparar.getOrDefault(o.id(), List.of()))))
                    .toList() : List.of();
            List<PendienteVista> deHoy = que.preparar()
                    ? tareas.stream().filter(p -> p.fechaLimite().equals(dia)).toList() : List.of();
            ComidaDelDia comida = que.pasa() ? comidas.get(dia) : null;
            if (eventos.isEmpty() && deHoy.isEmpty() && comida == null) {
                continue;
            }
            Tramo tramo = porClave.computeIfAbsent(clave(hoy, dia), c -> tramoVacio(c, hoy, dia));
            tramo.dias().add(new Dia(dia, Plazos.falta(hoy, dia), Plazos.urgencia(hoy, dia),
                    eventos, deHoy, comida));
        }
        porClave.values().forEach(t -> tramos.add(new Tramo(t.clave(), t.titulo(), t.detalle(), List.copyOf(t.dias()))));

        int masAdelante = que.preparar() ? (int) tareas.stream().filter(p -> p.fechaLimite().isAfter(hasta)).count() : 0;
        List<PendienteVista> prisa = desde.equals(hoy) ? tareas.stream().filter(p -> p.correPrisa(hoy))
                .sorted(Comparator.comparing(PendienteVista::fechaLimite)
                        .thenComparing(PendienteVista::importante, Comparator.reverseOrder()))
                .toList() : List.of();
        return new AgendaPorDias(desde, hasta, que, List.copyOf(tramos), que.preparar() ? hechos : List.of(),
                masAdelante, prisa);
    }

    private static String clave(LocalDate hoy, LocalDate dia) {
        LocalDate domingo = hoy.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        if (dia.equals(hoy)) {
            return "hoy";
        }
        if (dia.isAfter(hoy) && !dia.isAfter(domingo)) {
            return "semana";
        }
        if (dia.isAfter(domingo) && !dia.isAfter(domingo.plusWeeks(1))) {
            return "siguiente";
        }
        return "semana-" + dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private static Tramo tramoVacio(String clave, LocalDate hoy, LocalDate dia) {
        LocalDate domingo = hoy.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        List<Dia> dias = new ArrayList<>();
        return switch (clave) {
            case "hoy" -> new Tramo(clave, "Hoy", null, dias);
            case "semana" -> new Tramo(clave, "Esta semana", Plazos.desdeHasta(hoy.plusDays(1), domingo),
                    dias);
            case "siguiente" -> new Tramo(clave, "La semana que viene",
                    Plazos.desdeHasta(domingo.plusDays(1), domingo.plusWeeks(1)), dias);
            default -> {
                LocalDate lunes = dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                String fechas = Plazos.desdeHasta(lunes, lunes.plusDays(6));
                yield new Tramo(clave, "Semana " + fechas, fechas, dias);
            }
        };
    }
}
