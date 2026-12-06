package es.thirdparent.correo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.validation.Validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import es.thirdparent.agenda.dto.AgendaForm;
import es.thirdparent.agenda.dto.Ocurrencia;
import es.thirdparent.agenda.model.TipoAgenda;
import es.thirdparent.agenda.service.AgendaService;
import es.thirdparent.comedor.dto.MenuGuardado;
import es.thirdparent.comedor.dto.MenuLeido;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.correo.model.EstadoCorreo;
import es.thirdparent.correo.repository.CorreoLeidoRepository;
import es.thirdparent.correo.service.Adjunto;
import es.thirdparent.correo.service.ClienteIa;
import es.thirdparent.correo.service.CorreoEntrante;
import es.thirdparent.correo.service.DescargaEnlaces;
import es.thirdparent.correo.service.Enlace;
import es.thirdparent.correo.service.Extraccion;
import es.thirdparent.correo.service.Extraccion.Cosa;
import es.thirdparent.correo.service.IaNoDisponibleException;
import es.thirdparent.correo.service.ProcesadorCorreo;
import es.thirdparent.correo.service.ReglasRemitenteService;
import es.thirdparent.hijos.dto.HijoPistas;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;
import es.thirdparent.pendientes.dto.PendienteForm;
import es.thirdparent.pendientes.model.TipoPendiente;
import es.thirdparent.pendientes.service.PendientesService;

/**
 * Spec correo-del-cole, «Circular de la excursión», «Correo informativo», «Sin hijo nombrado», «Recordatorio del
 * cole», «Sin fecha», «Adjunto que no se envía», «Cosa pasada» y «Circular enlazada desde Alexia»: de lo que
 * devuelve la IA a lo que se crea, con la IA, la descarga y los servicios sustituidos por dobles.
 */
class ProcesadorCorreoTest {

    private static final Long FAMILIA = 1L;
    private static final Long CORREO = 9L;
    private static final LocalDate EXCURSION = LocalDate.of(2026, 12, 16);

    private final ClienteIa ia = mock(ClienteIa.class);
    private final AgendaService agenda = mock(AgendaService.class);
    private final PendientesService pendientes = mock(PendientesService.class);
    private final HijosService hijos = mock(HijosService.class);
    private final CorreoLeidoRepository correos = mock(CorreoLeidoRepository.class);
    private final PlatformTransactionManager transacciones = mock(PlatformTransactionManager.class);
    private final DescargaEnlaces descargas = mock(DescargaEnlaces.class);
    private final ReglasRemitenteService reglas = mock(ReglasRemitenteService.class);
    private final ComedorService comedor = mock(ComedorService.class);
    private final ProcesadorCorreo procesador = new ProcesadorCorreo(ia, agenda, pendientes, hijos, correos,
            Validation.buildDefaultValidatorFactory().getValidator(), transacciones,
            Clock.fixed(Instant.parse("2026-12-03T09:00:00Z"), RelojConfig.ZONA), descargas, reglas, comedor);
    private final CorreoLeido registro = new CorreoLeido(FAMILIA, "<a@cole.es>", "Excursión a la granja",
            Instant.parse("2026-12-03T08:00:00Z"), "https://mail.google.com/x");

    @BeforeEach
    void preparar() {
        when(hijos.vistas(FAMILIA)).thenReturn(List.of(new HijoVista(1L, "Lucía", "coral"),
                new HijoVista(2L, "Mario", "azul")));
        when(hijos.pistas(FAMILIA)).thenReturn(List.of(
                new HijoPistas(1L, "Lucía", "3º B de Primaria", "Ana Ruiz", null, null),
                new HijoPistas(2L, "Mario", "5º A de Primaria", null, "natación", null)));
        when(reglas.para(eq(FAMILIA), any())).thenReturn(Optional.empty());
        when(correos.findByIdAndFamiliaId(CORREO, FAMILIA)).thenReturn(Optional.of(registro));
        when(transacciones.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(pendientes.sinHacerEl(eq(FAMILIA), any())).thenReturn(Map.of());
    }

    private static CorreoEntrante correo(Adjunto... adjuntos) {
        return new CorreoEntrante(1, "<a@cole.es>", Instant.parse("2026-12-03T08:00:00Z"), "Excursión a la granja",
                "Texto", List.of(adjuntos), "https://mail.google.com/x");
    }

    private static Cosa agenda(String titulo, String tipo, String fecha, List<String> hijos) {
        return new Cosa("agenda", titulo, tipo, fecha, null, null, hijos, List.of(), null, null);
    }

    private static Cosa pendiente(String titulo, String tipo, String fecha, List<String> hijos, Integer ligadaA) {
        return new Cosa("pendiente", titulo, tipo, fecha, null, null, hijos, List.of(), ligadaA, null);
    }

    private void devuelve(Extraccion extraccion) {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(extraccion);
    }

    /** Spec correo-del-cole, «Circular de la excursión». */
    @Test
    void creaLaExcursionYSusPendientesLigados() {
        devuelve(new Extraccion(List.of(
                agenda("Excursión a la granja", "COLE", "2026-12-16", List.of("Lucía")),
                pendiente("Firmar la autorización", "TRAMITE", "2026-12-12", List.of("lucia"), 0),
                pendiente("Pagar la excursión", "PAGO", "2026-12-12", List.of("Lucía"), 0)), List.of(), false));
        when(agenda.ocurrencias(FAMILIA, EXCURSION, EXCURSION)).thenReturn(List.of());
        when(agenda.crear(eq(FAMILIA), any(), eq(CORREO))).thenReturn(50L);

        EstadoCorreo estado = procesador.procesar(FAMILIA, CORREO, correo());

        ArgumentCaptor<AgendaForm> excursion = ArgumentCaptor.forClass(AgendaForm.class);
        verify(agenda).crear(eq(FAMILIA), excursion.capture(), eq(CORREO));
        assertThat(excursion.getValue().getTitulo()).isEqualTo("Excursión a la granja");
        assertThat(excursion.getValue().getTipo()).isEqualTo(TipoAgenda.COLE);
        assertThat(excursion.getValue().getFecha()).isEqualTo(EXCURSION);
        assertThat(excursion.getValue().getHijos()).containsExactly(1L);

        ArgumentCaptor<PendienteForm> pend = ArgumentCaptor.forClass(PendienteForm.class);
        verify(pendientes, org.mockito.Mockito.times(2)).crear(eq(FAMILIA), pend.capture(), eq(CORREO));
        assertThat(pend.getAllValues()).extracting(PendienteForm::getTitulo)
                .containsExactly("Firmar la autorización", "Pagar la excursión");
        assertThat(pend.getAllValues()).allSatisfy(p -> {
            assertThat(p.getAgendaId()).isEqualTo(50L);
            assertThat(p.getHijos()).containsExactly(1L);
            assertThat(p.getFechaLimite()).isEqualTo(LocalDate.of(2026, 12, 12));
        });
        assertThat(pend.getAllValues().get(1).getTipo()).isEqualTo(TipoPendiente.PAGO);
        assertThat(estado).isEqualTo(EstadoCorreo.CREADO);
        assertThat(registro.getEstado()).isEqualTo(EstadoCorreo.CREADO);
        assertThat(registro.lineasCreado()).containsExactly("Excursión a la granja (16 de diciembre)",
                "Firmar la autorización (antes del 12 de diciembre)", "Pagar la excursión (antes del 12 de diciembre)");
    }

    /**
     * Spec correo-del-cole, «Por el curso» (lo que se envía: cada hijo con sus pistas) y «Lo que queda de un correo»
     * (se anota el remitente).
     */
    @Test
    void laIaRecibeLasPistasYSeAnotaElRemitente() {
        devuelve(new Extraccion(List.of(), List.of(), true));
        CorreoEntrante deLaTutora = new CorreoEntrante(1, "<a@cole.es>", Instant.parse("2026-12-03T08:00:00Z"),
                "Excursión de 5º", "Texto", List.of(), "https://mail.google.com/x", List.of(), "tutoras5@cole.es");

        procesador.procesar(FAMILIA, CORREO, deLaTutora);

        verify(ia).extraer(eq(deLaTutora), anyList(), eq(List.of(
                "Lucía (curso y clase: 3º B de Primaria; tutor o tutora: Ana Ruiz)",
                "Mario (curso y clase: 5º A de Primaria; extraescolares y actividades: natación)")), anyList());
        assertThat(registro.getRemitente()).isEqualTo("tutoras5@cole.es");
    }

    /** Spec correo-del-cole, «Correos de la profesora de Mario»: la regla manda sobre lo que diga la IA. */
    @Test
    void unaReglaPorRemitenteMandaSobreLaIa() {
        devuelve(new Extraccion(List.of(
                agenda("Celebración de Navidad", "COLE", "2026-12-16", List.of("Lucía")),
                pendiente("Traer una vela", "MATERIAL", "2026-12-15", List.of(), 0)), List.of(), false));
        when(reglas.para(FAMILIA, "profe.mario@cole.es")).thenReturn(Optional.of(java.util.Set.of(2L)));
        when(agenda.ocurrencias(FAMILIA, EXCURSION, EXCURSION)).thenReturn(List.of());
        when(agenda.crear(eq(FAMILIA), any(), eq(CORREO))).thenReturn(50L);

        procesador.procesar(FAMILIA, CORREO, new CorreoEntrante(1, "<a@cole.es>",
                Instant.parse("2026-12-03T08:00:00Z"), "Religión", "Texto", List.of(), "https://mail.google.com/x",
                List.of(), "profe.mario@cole.es"));

        ArgumentCaptor<AgendaForm> cosa = ArgumentCaptor.forClass(AgendaForm.class);
        verify(agenda).crear(eq(FAMILIA), cosa.capture(), eq(CORREO));
        assertThat(cosa.getValue().getHijos()).containsExactly(2L);
        ArgumentCaptor<PendienteForm> pend = ArgumentCaptor.forClass(PendienteForm.class);
        verify(pendientes).crear(eq(FAMILIA), pend.capture(), eq(CORREO));
        assertThat(pend.getValue().getHijos()).containsExactly(2L);
    }

    /** Spec correo-del-cole, «Correo informativo». */
    @Test
    void unCorreoInformativoNoCreaNada() {
        devuelve(new Extraccion(List.of(), List.of(), true));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.SIN_NADA);
        verify(agenda, never()).crear(anyLong(), any(), any());
        verify(pendientes, never()).crear(anyLong(), any(), any());
        assertThat(registro.getEstado()).isEqualTo(EstadoCorreo.SIN_NADA);
    }

    /** Spec correo-del-cole, «Sin hijo nombrado». */
    @Test
    void sinHijoNombradoEsDeTodaLaFamilia() {
        LocalDate dia22 = LocalDate.of(2026, 12, 22);
        devuelve(new Extraccion(List.of(agenda("No hay clase", "COLE", "2026-12-22", List.of("Pedro"))), List.of(),
                false));
        when(agenda.ocurrencias(FAMILIA, dia22, dia22)).thenReturn(List.of());

        procesador.procesar(FAMILIA, CORREO, correo());

        ArgumentCaptor<AgendaForm> form = ArgumentCaptor.forClass(AgendaForm.class);
        verify(agenda).crear(eq(FAMILIA), form.capture(), eq(CORREO));
        assertThat(form.getValue().getFecha()).isEqualTo(dia22);
        assertThat(form.getValue().getHijos()).isEmpty();
    }

    /**
     * Spec correo-del-cole, «Recordatorio del cole»: aunque la IA no lo reconozca, la comparación de respaldo lo
     * encuentra, también si la IA elige otro tipo.
     */
    @Test
    void loQueYaEstabaNoSeRepite() {
        devuelve(new Extraccion(List.of(
                agenda("Excursión granja", "OTRO", "2026-12-16", List.of("Lucía")),
                pendiente("Firmar autorización", "TRAMITE", "2026-12-12", List.of("Lucía"), 0)), List.of(), false));
        when(agenda.ocurrencias(FAMILIA, EXCURSION, EXCURSION)).thenReturn(List.of(new Ocurrencia(50L,
                "Excursión a la granja", TipoAgenda.COLE, EXCURSION, null, null, false, false, List.of())));
        when(pendientes.sinHacerEl(FAMILIA, LocalDate.of(2026, 12, 12)))
                .thenReturn(Map.of(60L, "Firmar la autorización"));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.YA_ESTABA);
        verify(agenda, never()).crear(anyLong(), any(), any());
        verify(pendientes, never()).crear(anyLong(), any(), any());
        assertThat(registro.lineasMotivos()).containsExactly("«Excursión a la granja» ya estaba apuntado.",
                "«Firmar la autorización» ya estaba apuntado.");
    }

    /** Spec correo-del-cole, «Sin fecha». */
    @Test
    void sinFechaQuedaPorRevisarYNoSeCrea() {
        devuelve(new Extraccion(List.of(pendiente("Disfraz para la función", "DISFRAZ", null, List.of("Mario"), null)),
                List.of("El correo no dice cuándo es la función."), false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.POR_REVISAR);
        verify(pendientes, never()).crear(anyLong(), any(), any());
        assertThat(registro.lineasMotivos()).containsExactly("El correo no dice cuándo es la función.",
                "Falta la fecha límite de «Disfraz para la función».");
    }

    /** Spec correo-del-cole, «Apuntar lo que faltaba»: lo que no se pudo apuntar se guarda como sugerencia. */
    @Test
    void loQueNoSePudoApuntarQuedaComoSugerencia() {
        devuelve(new Extraccion(List.of(new Cosa("pendiente", "Disfraz de pastor", "DISFRAZ", null, null, null,
                List.of("Mario"), List.of("Túnica marrón"), null, "Para la función de Navidad")), List.of(), false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.POR_REVISAR);
        assertThat(registro.listaSugerencias()).singleElement().satisfies(s -> {
            assertThat(s.esAgenda()).isFalse();
            assertThat(s.titulo()).isEqualTo("Disfraz de pastor");
            assertThat(s.tipo()).isEqualTo("DISFRAZ");
            assertThat(s.fecha()).isNull();
            assertThat(s.hijos()).containsExactly(2L);
            assertThat(s.material()).containsExactly("Túnica marrón");
            assertThat(s.notas()).isEqualTo("Para la función de Navidad");
        });
    }

    /** Spec correo-del-cole, «Adjunto que no se envía». */
    @Test
    void unaHojaDeCalculoNoSeEnviaYElHistorialLoDice() {
        devuelve(new Extraccion(List.of(), List.of(), true));
        Adjunto hoja = new Adjunto("lista.xlsx", "application/vnd.ms-excel", 3, new byte[] {1, 2, 3});
        Adjunto pdf = new Adjunto("circular.pdf", "application/pdf", 3, new byte[] {1, 2, 3});

        assertThat(procesador.procesar(FAMILIA, CORREO, correo(hoja, pdf))).isEqualTo(EstadoCorreo.POR_REVISAR);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Adjunto>> enviados = ArgumentCaptor.forClass(List.class);
        verify(ia).extraer(any(), enviados.capture(), anyList(), anyList());
        assertThat(enviados.getValue()).containsExactly(pdf);
        assertThat(registro.lineasMotivos())
                .containsExactly("El adjunto «lista.xlsx» no se ha enviado: solo se leen PDF e imágenes.");
    }

    /** Spec correo-del-cole, «Cosa pasada»: hoy es 3 de diciembre. */
    @Test
    void loQueYaHaPasadoNoSeCreaNiSeRevisa() {
        LocalDate reunion = LocalDate.of(2026, 12, 15);
        devuelve(new Extraccion(List.of(
                agenda("Función de otoño", "COLE", "2026-12-01", List.of()),
                pendiente("Llevar el disfraz", "DISFRAZ", null, List.of(), 0),
                agenda("Reunión de padres", "COLE", "2026-12-15", List.of()),
                pendiente("Pagar la cuota", "PAGO", "2026-11-30", List.of(), null)), List.of(), false));
        when(agenda.ocurrencias(FAMILIA, reunion, reunion)).thenReturn(List.of());
        when(agenda.crear(eq(FAMILIA), any(), eq(CORREO))).thenReturn(51L);

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.CREADO);

        ArgumentCaptor<AgendaForm> creada = ArgumentCaptor.forClass(AgendaForm.class);
        verify(agenda).crear(eq(FAMILIA), creada.capture(), eq(CORREO));
        assertThat(creada.getValue().getFecha()).isEqualTo(reunion);
        verify(pendientes, never()).crear(anyLong(), any(), any());
        assertThat(registro.lineasCreado()).containsExactly("Reunión de padres (15 de diciembre)");
        assertThat(registro.lineasMotivos()).containsExactly("«Función de otoño» ya ha pasado.",
                "«Llevar el disfraz» ya ha pasado.", "«Pagar la cuota» ya ha pasado.");
    }

    /** Spec correo-del-cole, «Circular enlazada desde Alexia»: lo descargado se envía como un adjunto más. */
    @Test
    void losArchivosEnlazadosSeDescarganYSeEnvianALaIa() {
        devuelve(new Extraccion(List.of(), List.of(), true));
        Adjunto circular = new Adjunto("Circular.pdf", "application/pdf", 3, new byte[] {1, 2, 3});
        Enlace alexia = new Enlace("Circular.pdf", "https://web2.alexiaedu.com/Repositorio.aspx?token=1");
        Enlace roto = new Enlace("Menú.pdf", "https://web2.alexiaedu.com/Repositorio.aspx?token=2");
        when(descargas.descargar(List.of(alexia, roto)))
                .thenReturn(new DescargaEnlaces.Descargas(List.of(circular), List.of("Menú.pdf")));
        CorreoEntrante correo = new CorreoEntrante(1, "<a@cole.es>", Instant.parse("2026-12-03T08:00:00Z"),
                "Circular", "Adjunto remitimos circular.", List.of(), "https://mail.google.com/x",
                List.of(alexia, roto));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo)).isEqualTo(EstadoCorreo.POR_REVISAR);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Adjunto>> enviados = ArgumentCaptor.forClass(List.class);
        verify(ia).extraer(any(), enviados.capture(), anyList(), anyList());
        assertThat(enviados.getValue()).containsExactly(circular);
        assertThat(registro.lineasMotivos())
                .containsExactly("No se ha podido descargar «Menú.pdf» desde el enlace del correo.");
    }

    @Test
    void siLaIaFallaElCorreoNoCambia() {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenThrow(new IaNoDisponibleException("caída"));

        assertThatThrownBy(() -> procesador.procesar(FAMILIA, CORREO, correo()))
                .isInstanceOf(IaNoDisponibleException.class);
        assertThat(registro.getEstado()).isEqualTo(EstadoCorreo.PENDIENTE);
    }

    /** Spec comedor, «Menú del mes»: el menú va al comedor, no a la agenda, y el historial lo dice. */
    @Test
    void elMenuDelMesVaAlComedor() {
        devuelve(new Extraccion(List.of(), List.of(), true, new Extraccion.Menu(null, false, List.of(
                new Extraccion.DiaMenu("2026-12-09", "Macarrones", "Merluza", "Fruta"),
                new Extraccion.DiaMenu("2026-12-10", "Lentejas", "Pollo", "Yogur"),
                new Extraccion.DiaMenu("no es fecha", "Arroz", null, null)))));
        when(comedor.guardar(eq(FAMILIA), any(), eq(CORREO))).thenReturn(Optional.of(new MenuGuardado("General",
                false, 2, LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 10))));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.CREADO);

        ArgumentCaptor<MenuLeido> leido = ArgumentCaptor.forClass(MenuLeido.class);
        verify(comedor).guardar(eq(FAMILIA), leido.capture(), eq(CORREO));
        assertThat(leido.getValue().dias()).extracting(MenuLeido.Dia::fecha)
                .containsExactly(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 10));
        verify(agenda, never()).crear(anyLong(), any(), any());
        assertThat(registro.lineasCreado())
                .containsExactly("Menú del comedor «General»: 2 días, del 9 de diciembre al 10 de diciembre");
    }

    /** Spec comedor, «Cambia un día»: el historial dice que es un cambio. */
    @Test
    void unCambioPuntualSeAnotaComoCambio() {
        devuelve(new Extraccion(List.of(), List.of(), true, new Extraccion.Menu(null, true, List.of(
                new Extraccion.DiaMenu("2026-12-10", "Crema de calabaza", null, null)))));
        when(comedor.guardar(eq(FAMILIA), any(), eq(CORREO))).thenReturn(Optional.of(new MenuGuardado("General",
                true, 1, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10))));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.CREADO);
        assertThat(registro.lineasCreado())
                .containsExactly("Cambio en el menú del comedor «General»: 1 día, el 10 de diciembre");
    }

    private static final LocalDate HOY = LocalDate.of(2026, 12, 3);
    private static final LocalDate PLANETARIO = LocalDate.of(2026, 12, 12);

    private static Cosa decidida(Cosa c, String decision, String apuntada) {
        return new Cosa(c.clase(), c.titulo(), c.tipo(), c.fecha(), c.horaInicio(), c.horaFin(), c.hijos(),
                c.material(), c.ligadaA(), c.notas(), decision, apuntada);
    }

    /** La excursión al Planetario del 12 a las 9:00 para Lucía, apuntada a mano: es la referencia A1. */
    private void conPlanetarioApuntado(boolean serie) {
        when(agenda.ocurrencias(FAMILIA, HOY, HOY.plusDays(120))).thenReturn(List.of(new Ocurrencia(70L,
                "Excursión al Planetario", TipoAgenda.COLE, PLANETARIO, java.time.LocalTime.of(9, 0), null, false,
                serie, List.of(new HijoVista(1L, "Lucía", "coral")))));
    }

    /** Spec correo-del-cole, «Lo ya apuntado viaja con el correo». */
    @Test
    void laIaRecibeLoYaApuntadoSinNotasNiIdentificadores() {
        devuelve(new Extraccion(List.of(), List.of(), true));
        HijoVista lucia = new HijoVista(1L, "Lucía", "coral");
        when(agenda.ocurrencias(FAMILIA, HOY, HOY.plusDays(120))).thenReturn(List.of(
                new Ocurrencia(70L, "Excursión al Planetario", TipoAgenda.COLE, PLANETARIO,
                        java.time.LocalTime.of(9, 0), java.time.LocalTime.of(14, 0), false, false, List.of(lucia)),
                new Ocurrencia(71L, "Natación", TipoAgenda.EXTRAESCOLAR, LocalDate.of(2026, 12, 7),
                        java.time.LocalTime.of(17, 30), null, false, true, List.of()),
                new Ocurrencia(71L, "Natación", TipoAgenda.EXTRAESCOLAR, LocalDate.of(2026, 12, 14),
                        java.time.LocalTime.of(17, 30), null, false, true, List.of())));
        when(pendientes.sinHacer(FAMILIA)).thenReturn(List.of(
                new es.thirdparent.pendientes.dto.PendienteVista(80L, "Pagar el comedor", TipoPendiente.PAGO,
                        LocalDate.of(2026, 11, 30), false, false, true, List.of(), List.of(), null),
                new es.thirdparent.pendientes.dto.PendienteVista(81L, "Firmar la autorización",
                        TipoPendiente.TRAMITE, LocalDate.of(2026, 12, 10), false, false, false, List.of(lucia),
                        List.of(), null)));

        procesador.procesar(FAMILIA, CORREO, correo());

        // La serie va una vez y el pendiente vencido no va.
        verify(ia).extraer(any(), anyList(), anyList(), eq(List.of(
                "A1 | agenda | COLE | 2026-12-12 | 09:00-14:00 | Excursión al Planetario | Lucía",
                "A2 | agenda | EXTRAESCOLAR | se repite, la próxima vez el 2026-12-07 | 17:30 | Natación | toda la familia",
                "P1 | pendiente | TRAMITE | antes del 2026-12-10 | - | Firmar la autorización | Lucía")));
    }

    /** Spec correo-del-cole, «Recordatorio con otras palabras». */
    @Test
    void laIaReconoceLaMismaExcursionYLigaLaAutorizacion() {
        conPlanetarioApuntado(false);
        devuelve(new Extraccion(List.of(
                decidida(agenda("Salida al Planetario de Madrid", "COLE", "2026-12-12", List.of("Lucía")),
                        Cosa.YA_ESTABA, "a1"),
                pendiente("Firmar la autorización", "TRAMITE", "2026-12-10", List.of("Lucía"), 0)), List.of(),
                false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.CREADO);

        verify(agenda, never()).crear(anyLong(), any(), any());
        ArgumentCaptor<PendienteForm> pend = ArgumentCaptor.forClass(PendienteForm.class);
        verify(pendientes).crear(eq(FAMILIA), pend.capture(), eq(CORREO));
        assertThat(pend.getValue().getAgendaId()).isEqualTo(70L);
        assertThat(registro.lineasMotivos()).containsExactly("«Excursión al Planetario» ya estaba apuntado.");
    }

    /** Spec correo-del-cole, «Apuntado a mano». */
    @Test
    void loApuntadoAManoConOtroTituloYaEstaba() {
        LocalDate reunion = LocalDate.of(2026, 12, 15);
        when(agenda.ocurrencias(FAMILIA, HOY, HOY.plusDays(120))).thenReturn(List.of(new Ocurrencia(72L,
                "Reunión con la tutora", TipoAgenda.COLE, reunion, null, null, false, false, List.of())));
        devuelve(new Extraccion(List.of(decidida(agenda("Reunión de padres", "COLE", "2026-12-15", List.of()),
                Cosa.YA_ESTABA, "A1")), List.of(), false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.YA_ESTABA);
        verify(agenda, never()).crear(anyLong(), any(), any());
        assertThat(registro.lineasMotivos()).containsExactly("«Reunión con la tutora» ya estaba apuntado.");
    }

    /** Una referencia que no existe o es de otra clase no vale: se trata como nueva. */
    @Test
    void unaReferenciaQueNoValeSeTrataComoNueva() {
        conPlanetarioApuntado(false);
        devuelve(new Extraccion(List.of(decidida(agenda("Función de Navidad", "COLE", "2026-12-19", List.of()),
                Cosa.YA_ESTABA, "P1")), List.of(), false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.CREADO);
        verify(agenda).crear(eq(FAMILIA), any(), eq(CORREO));
    }

    /** Spec correo-del-cole, «Se aplaza la excursión». */
    @Test
    void unCambioCorrigeLaFechaYLaHoraYRespetaLoDemas() {
        conPlanetarioApuntado(false);
        AgendaForm apuntada = new AgendaForm();
        apuntada.setTitulo("Excursión al Planetario");
        apuntada.setTipo(TipoAgenda.COLE);
        apuntada.setFecha(PLANETARIO);
        apuntada.setHoraInicio(java.time.LocalTime.of(9, 0));
        apuntada.setNotas("Llevar almuerzo");
        apuntada.setHijos(List.of(1L));
        when(agenda.formulario(FAMILIA, 70L)).thenReturn(apuntada);
        devuelve(new Extraccion(List.of(decidida(new Cosa("agenda", "Salida al Planetario", "OTRO", "2026-12-15",
                "10:00", null, List.of(), List.of(), null, "Nueva fecha"), Cosa.CAMBIA, "A1")), List.of(), false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.CREADO);

        ArgumentCaptor<AgendaForm> form = ArgumentCaptor.forClass(AgendaForm.class);
        verify(agenda).actualizar(eq(FAMILIA), eq(70L), form.capture());
        assertThat(form.getValue().getFecha()).isEqualTo(LocalDate.of(2026, 12, 15));
        assertThat(form.getValue().getHoraInicio()).isEqualTo(java.time.LocalTime.of(10, 0));
        assertThat(form.getValue().getTitulo()).isEqualTo("Excursión al Planetario");
        assertThat(form.getValue().getTipo()).isEqualTo(TipoAgenda.COLE);
        assertThat(form.getValue().getNotas()).isEqualTo("Llevar almuerzo");
        assertThat(form.getValue().getHijos()).containsExactly(1L);
        verify(agenda, never()).crear(anyLong(), any(), any());
        assertThat(registro.lineasCreado())
                .containsExactly("Excursión al Planetario: ahora el 15 de diciembre a las 10:00");
    }

    /** Un pendiente que cambia de fecha límite se corrige, sin crear otro. */
    @Test
    void unCambioCorrigeLaFechaLimiteDelPendiente() {
        when(pendientes.sinHacer(FAMILIA)).thenReturn(List.of(new es.thirdparent.pendientes.dto.PendienteVista(81L,
                "Firmar la autorización", TipoPendiente.TRAMITE, LocalDate.of(2026, 12, 10), false, false, false,
                List.of(), List.of(), null)));
        PendienteForm apuntado = new PendienteForm();
        apuntado.setTitulo("Firmar la autorización");
        apuntado.setTipo(TipoPendiente.TRAMITE);
        apuntado.setFechaLimite(LocalDate.of(2026, 12, 10));
        when(pendientes.formulario(FAMILIA, 81L)).thenReturn(apuntado);
        devuelve(new Extraccion(List.of(decidida(pendiente("Autorización", "TRAMITE", "2026-12-11", List.of(),
                null), Cosa.CAMBIA, "P1")), List.of(), false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.CREADO);

        ArgumentCaptor<PendienteForm> form = ArgumentCaptor.forClass(PendienteForm.class);
        verify(pendientes).actualizar(eq(FAMILIA), eq(81L), form.capture());
        assertThat(form.getValue().getFechaLimite()).isEqualTo(LocalDate.of(2026, 12, 11));
        assertThat(form.getValue().getTitulo()).isEqualTo("Firmar la autorización");
        verify(pendientes, never()).crear(anyLong(), any(), any());
        assertThat(registro.lineasCreado()).containsExactly("Firmar la autorización: ahora antes del 11 de diciembre");
    }

    /** Spec correo-del-cole, «Cambio en una serie». */
    @Test
    void unCambioEnUnaSerieQuedaPorRevisar() {
        conPlanetarioApuntado(true);
        devuelve(new Extraccion(List.of(decidida(agenda("Excursión al Planetario", "COLE", "2026-12-13",
                List.of()), Cosa.CAMBIA, "A1")), List.of(), false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.POR_REVISAR);
        verify(agenda, never()).actualizar(anyLong(), anyLong(), any());
        verify(agenda, never()).crear(anyLong(), any(), any());
    }

    /** Spec correo-del-cole, «Se cancela». */
    @Test
    void unaCancelacionNoBorraYQuedaPorRevisar() {
        conPlanetarioApuntado(false);
        devuelve(new Extraccion(List.of(decidida(agenda("Excursión al Planetario", "COLE", "2026-12-12",
                List.of()), Cosa.CANCELA, "A1")), List.of(), false));

        assertThat(procesador.procesar(FAMILIA, CORREO, correo())).isEqualTo(EstadoCorreo.POR_REVISAR);
        verify(agenda, never()).borrar(anyLong(), anyLong());
        verify(agenda, never()).actualizar(anyLong(), anyLong(), any());
        verify(agenda, never()).crear(anyLong(), any(), any());
        assertThat(registro.lineasMotivos()).containsExactly(
                "El cole avisa de que se cancela «Excursión al Planetario» (12 de diciembre). Bórralo si es así.");
    }
}
