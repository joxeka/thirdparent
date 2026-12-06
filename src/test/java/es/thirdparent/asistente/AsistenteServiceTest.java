package es.thirdparent.asistente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.asistente.dto.Opcion;
import es.thirdparent.asistente.dto.Turno;
import es.thirdparent.asistente.model.Pregunta;
import es.thirdparent.asistente.service.AsistenteService;
import es.thirdparent.asistente.service.InterpreteAsistente;
import es.thirdparent.asistente.service.SesionAsistente;
import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.config.ProveedorIa;
import es.thirdparent.correo.service.Adjunto;
import es.thirdparent.correo.service.ClienteIa;
import es.thirdparent.correo.service.CorreoEntrante;
import es.thirdparent.correo.service.Extraccion;
import es.thirdparent.correo.service.IaNoDisponibleException;
import es.thirdparent.hijos.dto.HijoPistas;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;
import jakarta.validation.Validation;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Spec asistente: «Respuesta con botón», «Cerrar sin apuntar», «Tutoría completa», «Falta para quién», «Falta el
 * día», «Un solo hijo», «A las 5», «Cuaderno firmado», «Descartar», «Cambiar el día», «Tutoría apuntada» y
 * «Servicio caído». La IA es un doble con respuestas grabadas; nunca se llama al servicio real.
 */
class AsistenteServiceTest {

    /** Sábado 5 de diciembre de 2026, 11:00 en Madrid. */
    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), RelojConfig.ZONA);
    private static final LocalDate JUEVES = LocalDate.of(2026, 12, 10);
    private static final HijoPistas LUCIA = new HijoPistas(5L, "Lucía", "3º B de Primaria", null, null, null);
    private static final HijoPistas PABLO = new HijoPistas(6L, "Pablo", null, null, null, null);

    private final IaDeMentira ia = new IaDeMentira();
    private final JsonMapper json = JsonMapper.builder().build();
    private final HijosService hijosService = mock(HijosService.class);
    private final AgendaService agendaService = mock(AgendaService.class);
    private final PendientesService pendientesService = mock(PendientesService.class);
    private final SesionAsistente sesion = new SesionAsistente();
    private AsistenteService asistente;

    @BeforeEach
    void preparar() {
        CorreoAjustes ajustes = new CorreoAjustes(ProveedorIa.OPENAI, "clave", null, "", "", Duration.ofMinutes(15),
                null, DataSize.ofMegabytes(10), 3, null, List.of());
        asistente = new AsistenteService(sesion, new InterpreteAsistente(ia, json), hijosService, agendaService,
                pendientesService, ajustes, Validation.buildDefaultValidatorFactory().getValidator(), HOY);
        dosHijos();
    }

    private void dosHijos() {
        when(hijosService.pistas(1L)).thenReturn(List.of(LUCIA, PABLO));
        when(hijosService.vistas(1L)).thenReturn(List.of(new HijoVista(5L, "Lucía", "coral"),
                new HijoVista(6L, "Pablo", "azul")));
    }

    private static String tutoria(String preparar) {
        return """
                {"cosas":[{"clase":"agenda","titulo":"Tutoría","tipo":"COLE","fecha":"2026-12-10",
                  "hora_inicio":"17:00","hora_fin":null,"hijos":["Lucía"],"material":[],"ligada_a":null,"notas":null}
                  %s],
                 "para_quien_dicho":true,"sin_preparar":false,"semanal":false,"entendida":true}
                """.formatted(preparar);
    }

    private static final String CUADERNO = """
            ,{"clase":"pendiente","titulo":"Llevar el cuaderno de lecturas firmado","tipo":"TRAMITE",
              "fecha":"2026-12-10","hora_inicio":null,"hora_fin":null,"hijos":["Lucía"],"material":[],
              "ligada_a":0,"notas":null}""";

    /** Spec asistente, «Tutoría completa» y «A las 5». */
    @Test
    void tutoriaCompletaSoloPreguntaSiHayQuePreparar() {
        ia.responde(tutoria(""));

        Turno t = asistente.frase(1L, "apunta la tutoría de Lucía el jueves a las 5");

        assertThat(t.pregunta()).isEqualTo(Pregunta.PREPARAR);
        assertThat(t.mensajes()).containsExactly("¿Hay que preparar o llevar algo para «Tutoría»?");
        assertThat(t.opciones()).extracting(Opcion::etiqueta).containsExactly("No, nada");
        Turno revision = asistente.responder(1L, Pregunta.PREPARAR, "no");
        assertThat(revision.revision()).singleElement().satisfies(c -> {
            assertThat(c.titulo()).isEqualTo("Tutoría");
            assertThat(c.dia()).isEqualTo("jueves 10 de diciembre");
            assertThat(c.hora()).isEqualTo("17:00");
            assertThat(c.para()).extracting(HijoVista::nombre).containsExactly("Lucía");
        });
    }

    /** Spec asistente, «Qué se envía»: la frase, lo entendido, la pregunta, hoy y los hijos con sus pistas. */
    @Test
    void enviaSoloLoQueDiceLaSpec() {
        ia.responde(tutoria(""));
        asistente.frase(1L, "apunta la tutoría de Lucía el jueves a las 5");
        ia.responde(tutoria(CUADERNO));
        asistente.frase(1L, "sí, llevar el cuaderno de lecturas firmado");

        String segundo = ia.textos.get(1);
        assertThat(segundo).contains("Hoy es sábado, 5 de diciembre de 2026")
                .contains("Lucía (curso y clase: 3º B de Primaria); Pablo")
                .contains("\"titulo\":\"Tutoría\"")
                .contains("¿Hay que preparar o llevar algo para ello?")
                .contains("sí, llevar el cuaderno de lecturas firmado");
        assertThat(ia.instrucciones).contains("\"a las 5\" son las 17:00");
    }

    /** Spec asistente, «Cuaderno firmado» y «Tutoría apuntada»: las dos cosas, ligadas, en una vez. */
    @Test
    void cuadernoFirmadoLigadoALaTutoria() {
        when(agendaService.crear(eq(1L), any())).thenReturn(40L);
        ia.responde(tutoria(""));
        asistente.frase(1L, "apunta la tutoría de Lucía el jueves a las 5");
        ia.responde(tutoria(CUADERNO));

        Turno revision = asistente.frase(1L, "sí, llevar el cuaderno de lecturas firmado");

        assertThat(revision.revision()).hasSize(2);
        assertThat(revision.revision().get(1)).satisfies(c -> {
            assertThat(c.titulo()).isEqualTo("Llevar el cuaderno de lecturas firmado");
            assertThat(c.dia()).isEqualTo("Antes del jueves 10 de diciembre");
            assertThat(c.para()).extracting(HijoVista::nombre).containsExactly("Lucía");
        });
        verify(agendaService, never()).crear(any(), any());

        Turno hecho = asistente.apuntar(1L);

        assertThat(hecho.apuntado()).startsWith("Tutoría, jueves 10 de diciembre a las 17:00");
        // Spec agenda, «Volver a sus días»: hoy es sábado 5 y la tutoría cae la semana siguiente.
        assertThat(hecho.enlace()).isEqualTo("/familia?desde=2026-12-10");
        verify(agendaService).crear(eq(1L), argThat(f -> f.getTipo() == TipoAgenda.COLE && f.getFecha().equals(JUEVES)
                && f.getHoraInicio().equals(LocalTime.of(17, 0)) && f.getHijos().equals(List.of(5L))));
        verify(pendientesService).crear(eq(1L), argThat(p -> p.getAgendaId().equals(40L)
                && p.getTipo() == TipoPendiente.TRAMITE && p.getFechaLimite().equals(JUEVES)
                && p.getHijos().equals(List.of(5L))));
        assertThat(sesion.actual(1L)).isNull();
    }

    /** Spec asistente, «Falta para quién» y «Respuesta con botón»: el botón no consulta a la IA. */
    @Test
    void faltaParaQuienYElBotonNoLlamaALaIa() {
        ia.responde("""
                {"cosas":[{"clase":"pendiente","titulo":"Llevar 3 € de la excursión","tipo":"PAGO","fecha":"2026-12-11",
                  "hora_inicio":null,"hora_fin":null,"hijos":[],"material":[],"ligada_a":null,"notas":null}],
                 "para_quien_dicho":false,"sin_preparar":false,"semanal":false,"entendida":true}
                """);

        Turno t = asistente.frase(1L, "el viernes hay que llevar 3 euros para la excursión");

        assertThat(t.pregunta()).isEqualTo(Pregunta.HIJOS);
        assertThat(t.opciones()).extracting(Opcion::etiqueta)
                .containsExactly("Lucía", "Pablo", "Los dos", "Toda la familia");
        Turno revision = asistente.responder(1L, Pregunta.HIJOS, "5");
        assertThat(ia.textos).hasSize(1);
        assertThat(revision.revision()).singleElement()
                .satisfies(c -> assertThat(c.para()).extracting(HijoVista::nombre).containsExactly("Lucía"));
    }

    /** Spec asistente, «Falta el día». */
    @Test
    void faltaElDia() {
        ia.responde("""
                {"cosas":[{"clase":"agenda","titulo":"Pediatra","tipo":"MEDICO","fecha":null,
                  "hora_inicio":null,"hora_fin":null,"hijos":["Pablo"],"material":[],"ligada_a":null,"notas":null}],
                 "para_quien_dicho":true,"sin_preparar":false,"semanal":false,"entendida":true}
                """);

        Turno t = asistente.frase(1L, "cita con el pediatra para Pablo");

        assertThat(t.pregunta()).isEqualTo(Pregunta.FECHA);
        assertThat(t.mensajes()).containsExactly("¿Qué día es?");
        assertThat(t.opciones()).extracting(Opcion::valor).containsExactly("2026-12-05", "2026-12-06", "2026-12-07");
        assertThat(asistente.responder(1L, Pregunta.FECHA, "2026-12-07").pregunta()).isEqualTo(Pregunta.HORA);
    }

    /** Spec asistente, «Días y horas»: una fecha ya pasada se avisa y se vuelve a preguntar. */
    @Test
    void fechaPasadaSePregunta() {
        ia.responde(tutoria("").replace("2026-12-10", "2026-12-01"));

        Turno t = asistente.frase(1L, "la tutoría de Lucía el martes 1 a las 5");

        assertThat(t.mensajes()).containsExactly("Esa fecha ya ha pasado.", "¿Qué día es?");
    }

    /** Spec asistente, «Un solo hijo». */
    @Test
    void conUnSoloHijoNoPreguntaParaQuien() {
        when(hijosService.pistas(1L)).thenReturn(List.of(LUCIA));
        when(hijosService.vistas(1L)).thenReturn(List.of(new HijoVista(5L, "Lucía", "coral")));
        ia.responde("""
                {"cosas":[{"clase":"agenda","titulo":"Cumpleaños de Marta","tipo":"CUMPLEANOS","fecha":"2026-12-12",
                  "hora_inicio":null,"hora_fin":null,"hijos":[],"material":[],"ligada_a":null,"notas":null}],
                 "para_quien_dicho":false,"sin_preparar":false,"semanal":false,"entendida":true}
                """);

        Turno t = asistente.frase(1L, "cumpleaños de Marta el sábado 12");

        assertThat(t.pregunta()).isEqualTo(Pregunta.HORA);
        assertThat(sesion.actual(1L).getHijos()).containsExactly(5L);
    }

    /** Spec asistente, «Cambiar el día». */
    @Test
    void cambiarElDiaVuelveAPreguntarlo() {
        ia.responde(tutoria(""));
        asistente.frase(1L, "apunta la tutoría de Lucía el jueves a las 5");
        asistente.responder(1L, Pregunta.PREPARAR, "no");

        Turno t = asistente.cambiar(1L, Pregunta.FECHA);

        assertThat(t.pregunta()).isEqualTo(Pregunta.FECHA);
        assertThat(t.mensajes()).containsExactly("¿Qué día es?");
    }

    /** Spec asistente, «Descartar» y «Cerrar sin apuntar»: nada se guarda y lo entendido se olvida. */
    @Test
    void descartarNoApuntaNada() {
        ia.responde(tutoria(""));
        asistente.frase(1L, "apunta la tutoría de Lucía el jueves a las 5");

        Turno t = asistente.descartar();

        assertThat(t.mensajes()).containsExactly("Vale, no apunto nada. ¿Qué quieres apuntar?");
        assertThat(sesion.actual(1L)).isNull();
        verify(agendaService, never()).crear(any(), any());
        verify(pendientesService, never()).crear(any(), any());
    }

    /** Spec asistente, «Servicio caído». */
    @Test
    void servicioCaidoOfreceElFormularioConLaFrase() {
        ia.falla = true;

        Turno t = asistente.frase(1L, "la reunión de padres el lunes");

        assertThat(t.formulario()).isTrue();
        assertThat(asistente.formularioAgenda(1L).getTitulo()).isEqualTo("la reunión de padres el lunes");
    }

    /** Spec asistente, «Cuando no se entiende»: lo semanal va al formulario. */
    @Test
    void loSemanalVaAlFormulario() {
        ia.responde("""
                {"cosas":[],"para_quien_dicho":false,"sin_preparar":false,"semanal":true,"entendida":true}
                """);

        Turno t = asistente.frase(1L, "natación de Pablo todos los martes");

        assertThat(t.formulario()).isTrue();
        assertThat(t.mensajes().get(0)).contains("cada semana");
    }

    /** Una respuesta a una pregunta que ya no está abierta no cambia nada. */
    @Test
    void respuestaFueraDeTurno() {
        assertThat(asistente.responder(1L, Pregunta.HIJOS, "5").mensajes())
                .containsExactly("Esa pregunta ya no está abierta. ¿Qué quieres apuntar?");
    }

    /** Un hijo que no es de la familia no se acepta como respuesta. */
    @Test
    void hijoDeOtraFamiliaNoSeAcepta() {
        ia.responde("""
                {"cosas":[{"clase":"pendiente","titulo":"Llevar 3 €","tipo":"PAGO","fecha":"2026-12-11",
                  "hora_inicio":null,"hora_fin":null,"hijos":[],"material":[],"ligada_a":null,"notas":null}],
                 "para_quien_dicho":false,"sin_preparar":false,"semanal":false,"entendida":true}
                """);
        asistente.frase(1L, "el viernes llevar 3 euros");

        assertThat(asistente.responder(1L, Pregunta.HIJOS, "99").pregunta()).isEqualTo(Pregunta.HIJOS);
    }

    /** Doble del servicio de IA: devuelve las respuestas grabadas en orden y guarda lo que recibe. */
    static final class IaDeMentira implements ClienteIa {

        private final Deque<String> respuestas = new ArrayDeque<>();
        final List<String> textos = new ArrayList<>();
        String instrucciones;
        boolean falla;

        void responde(String salida) {
            respuestas.add(salida);
        }

        @Override
        public Extraccion extraer(CorreoEntrante correo, List<Adjunto> adjuntos, List<String> hijos,
                List<String> apuntado) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String responder(String instrucciones, String texto, ObjectNode esquema) {
            if (falla) {
                throw new IaNoDisponibleException("caído");
            }
            this.instrucciones = instrucciones;
            textos.add(texto);
            return respuestas.removeFirst();
        }
    }
}
