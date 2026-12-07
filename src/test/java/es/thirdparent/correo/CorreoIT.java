package es.thirdparent.correo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import es.thirdparent.agenda.model.Agenda;
import es.thirdparent.agenda.repository.AgendaRepository;
import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.correo.model.ConexionCorreo;
import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.hijos.model.Hijo;
import es.thirdparent.correo.model.EstadoConexion;
import es.thirdparent.correo.model.EstadoCorreo;
import es.thirdparent.correo.repository.ConexionCorreoRepository;
import es.thirdparent.correo.repository.CorreoLeidoRepository;
import es.thirdparent.correo.service.ClienteIa;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.comedor.service.ComedorService;
import es.thirdparent.comedor.dto.MenuLeido;
import es.thirdparent.comedor.dto.ComidaDelDia;
import es.thirdparent.correo.service.CorreoEntrante;
import es.thirdparent.correo.service.CredencialesRechazadasException;
import es.thirdparent.correo.service.Extraccion;
import es.thirdparent.correo.service.Extraccion.Cosa;
import es.thirdparent.correo.service.FuenteCorreo;
import es.thirdparent.correo.service.IaNoDisponibleException;
import es.thirdparent.correo.service.Lote;
import es.thirdparent.correo.service.Marca;
import es.thirdparent.cuentas.repository.UsuarioRepository;
import es.thirdparent.pendientes.model.Pendiente;
import es.thirdparent.pendientes.repository.PendienteRepository;

/**
 * Spec correo-del-cole de punta a punta contra PostgreSQL, con el buzón y la IA sustituidos por dobles: «Conectar y
 * elegir la etiqueta», «Contraseña oculta», «Correo nuevo», «Correo ya leído», «Circular de la excursión»,
 * «Recordatorio del cole», «Corregir lo creado», «Desconectar», «Contraseña revocada» y «Dar por revisado»; spec
 * acceso, «Correo de otra familia»; y «Primera lectura» y «Primera lectura de un buzón VIP». Necesita DB_URL apuntando a una base de datos de pruebas cuyo nombre acabe en
 * «_test»; cada prueba deshace sus cambios.
 */
@SpringBootTest(properties = {"thirdparent.correo.clave-ia=clave-de-prueba",
        "thirdparent.correo.clave-cifrado=una-clave-de-cifrado-solo-para-pruebas",
        "thirdparent.correo.primera-lectura.maximo=2", "thirdparent.correo.primera-lectura.maximo-vip=3",
        "thirdparent.correo.primera-lectura.buzones-vip=vip@gmail.com"})
@AutoConfigureMockMvc
@Transactional
class CorreoIT {

    private static final String CLAVE = "abcdefghijklmnop";
    private final LocalDate hoy = LocalDate.now(RelojConfig.ZONA);
    private final LocalDate excursion = hoy.plusDays(3);

    /** La lectura «en segundo plano» corre en el mismo hilo, dentro de la transacción de la prueba. */
    @TestConfiguration
    static class EnElMismoHilo {
        @Bean(name = "applicationTaskExecutor")
        AsyncTaskExecutor applicationTaskExecutor() {
            return new TaskExecutorAdapter(new SyncTaskExecutor());
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private ConexionCorreoRepository conexiones;

    @Autowired
    private CorreoLeidoRepository correos;

    @Autowired
    private AgendaRepository agenda;

    @Autowired
    private PendienteRepository pendientes;

    @Autowired
    private EntityManager em;

    @Autowired
    private ComedorService comedor;

    @MockitoBean
    private FuenteCorreo fuente;

    @MockitoBean
    private ClienteIa ia;

    private MockHttpSession ana;

    @BeforeAll
    static void soloContraUnaBaseDeDatosDePruebas() {
        assertThat(System.getenv("DB_URL"))
                .as("DB_URL debe apuntar a una base de datos de pruebas (…_test), nunca a desarrollo ni producción")
                .isNotNull()
                .endsWith("_test");
    }

    @BeforeEach
    void familiaConUnaHija() throws Exception {
        ana = familia("Ana", "ana@ejemplo.es");
        mvc.perform(post("/hijos").session(ana).with(csrf())
                        .param("nombre", "Lucía").param("fechaNacimiento", "2019-04-02").param("color", "CORAL"))
                .andExpect(status().is3xxRedirection());
        when(fuente.etiquetas(any())).thenReturn(List.of("Colegio", "Otros"));
    }

    private MockHttpSession familia(String nombre, String correo) throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/registro").session(sesion).with(csrf())
                        .param("nombre", nombre).param("correo", correo)
                        .param("contrasena", "una-clave-larga").param("aceptaPrivacidad", "true"))
                .andExpect(status().is3xxRedirection());
        return sesion;
    }

    private Long familiaDe(String correo) {
        return usuarios.findByCorreo(correo).orElseThrow().getFamilia().getId();
    }

    private CorreoEntrante circular(String id, String asunto) {
        return new CorreoEntrante(10, id, Instant.now(), asunto, "La excursión es el día que dice la circular.",
                List.of(), "https://mail.google.com/mail/u/ana/#search/rfc822msgid%3A" + id);
    }

    private Extraccion excursionConAutorizacion() {
        return new Extraccion(List.of(
                new Cosa("agenda", "Excursión a la granja", "COLE", excursion.toString(), null, null,
                        List.of("Lucía"), List.of(), null, null),
                new Cosa("pendiente", "Firmar la autorización", "TRAMITE", excursion.minusDays(1).toString(), null,
                        null, List.of("Lucía"), List.of(), 0, null),
                new Cosa("pendiente", "Pagar la excursión", "PAGO", excursion.minusDays(1).toString(), null, null,
                        List.of("Lucía"), List.of(), 0, "5 euros")), List.of(), false);
    }

    /** Conecta el buzón de Ana con la etiqueta «Colegio»; la primera lectura trae {@code correos}. */
    private void conectarConCorreos(CorreoEntrante... correosNuevos) throws Exception {
        conectarConCorreos("Ana@Gmail.com", correosNuevos);
    }

    private void conectarConCorreos(String direccion, CorreoEntrante... correosNuevos) throws Exception {
        when(fuente.nuevos(any(), eq("Colegio"), isNull(), any()))
                .thenReturn(new Lote(List.of(correosNuevos), new Marca(1, 10)));
        mvc.perform(post("/correo/conectar").session(ana).with(csrf())
                        .param("direccion", direccion).param("contrasena", "abcd efgh ijkl mnop"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/correo/etiqueta").session(ana).with(csrf()).param("etiqueta", "Colegio"))
                .andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();
    }

    private List<Agenda> agendaDeAna() {
        return agenda.enRango(familiaDe("ana@ejemplo.es"), hoy, hoy.plusDays(30));
    }

    private List<Pendiente> pendientesDeAna() {
        return pendientes.findByFamiliaIdAndHechoFalseOrderByFechaLimiteAscIdAsc(familiaDe("ana@ejemplo.es"));
    }

    /**
     * Spec correo-del-cole, «Conectar y elegir la etiqueta», «Contraseña oculta», «Correo nuevo» y «Circular de la
     * excursión»: de conectar a ver lo creado en el panel.
     */
    @Test
    void deConectarAVerLoCreadoEnElPanel() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(excursionConAutorizacion());

        conectarConCorreos(circular("<excursion@cole.es>", "Excursión a la granja"));

        ConexionCorreo c = conexiones.findByFamiliaId(familiaDe("ana@ejemplo.es")).orElseThrow();
        assertThat(c.getEstado()).isEqualTo(EstadoConexion.ACTIVA);
        assertThat(c.getEtiqueta()).isEqualTo("Colegio");
        assertThat(c.getDireccion()).isEqualTo("ana@gmail.com");
        assertThat(c.getContrasenaCifrada()).isNotBlank().doesNotContain(CLAVE);
        assertThat(c.getUltimoUid()).isEqualTo(10);
        verify(fuente, org.mockito.Mockito.atLeastOnce()).etiquetas(new es.thirdparent.correo.service.Buzon("ana@gmail.com", CLAVE));

        Agenda creada = agendaDeAna().getFirst();
        assertThat(creada.getTitulo()).isEqualTo("Excursión a la granja");
        assertThat(creada.getFecha()).isEqualTo(excursion);
        assertThat(creada.getHijos()).extracting(h -> h.getNombre()).containsExactly("Lucía");
        assertThat(creada.getCorreoId()).isNotNull();
        assertThat(pendientesDeAna()).extracting(Pendiente::getTitulo)
                .containsExactly("Firmar la autorización", "Pagar la excursión");
        assertThat(pendientesDeAna()).allSatisfy(p -> assertThat(p.getAgendaId()).isEqualTo(creada.getId()));

        mvc.perform(get("/conectores").session(ana))
                .andExpect(content().string(containsString("ana@gmail.com")))
                .andExpect(content().string(not(containsString(CLAVE))))
                .andExpect(content().string(containsString("<span>Excursión a la granja</span><span class=\"visually-hidden\"> (se abre en otra pestaña)</span></a>")))
                .andExpect(content().string(containsString("apuntado")));
        mvc.perform(get("/familia").session(ana))
                .andExpect(content().string(containsString("Excursión a la granja")))
                .andExpect(content().string(containsString("Firmar la autorización")));
    }

    /** Spec correo-del-cole, «Correo ya leído»: pedir otra lectura no lo vuelve a procesar. */
    @Test
    void unCorreoYaLeidoNoSeVuelveAProcesar() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(excursionConAutorizacion());
        CorreoEntrante circular = circular("<excursion@cole.es>", "Excursión a la granja");
        conectarConCorreos(circular);
        when(fuente.nuevos(any(), eq("Colegio"), any(), any())).thenReturn(new Lote(List.of(circular),
                new Marca(1, 10)));

        mvc.perform(post("/correo/leer").session(ana).with(csrf())).andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();

        verify(ia, times(1)).extraer(any(), anyList(), anyList(), anyList());
        assertThat(agendaDeAna()).hasSize(1);
        assertThat(pendientesDeAna()).hasSize(2);
    }

    /** Spec correo-del-cole, «Recordatorio del cole». */
    @Test
    void unRecordatorioNoDuplicaLaExcursion() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(excursionConAutorizacion());
        conectarConCorreos(circular("<excursion@cole.es>", "Excursión a la granja"),
                circular("<recordatorio@cole.es>", "Recordatorio: excursión"));

        assertThat(agendaDeAna()).hasSize(1);
        assertThat(pendientesDeAna()).hasSize(2);
        CorreoLeido recordatorio = correos.findByFamiliaIdAndMensajeId(familiaDe("ana@ejemplo.es"),
                "<recordatorio@cole.es>").orElseThrow();
        assertThat(recordatorio.getEstado()).isEqualTo(EstadoCorreo.YA_ESTABA);
        assertThat(recordatorio.lineasMotivos()).contains("«Excursión a la granja» ya estaba apuntado.");
    }

    /** Spec correo-del-cole, «Corregir lo creado». */
    @Test
    void loCreadoSeCorrigeYSigueDiciendoDeQueCorreoViene() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(excursionConAutorizacion());
        conectarConCorreos(circular("<excursion@cole.es>", "Excursión a la granja"));
        Agenda creada = agendaDeAna().getFirst();

        mvc.perform(post("/agenda/" + creada.getId()).session(ana).with(csrf())
                        .param("titulo", "Excursión a la granja").param("tipo", "COLE")
                        .param("fecha", excursion.toString()).param("horaInicio", "09:30"))
                .andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();

        Agenda corregida = agenda.findById(creada.getId()).orElseThrow();
        assertThat(corregida.getHoraInicio()).hasToString("09:30");
        assertThat(corregida.getCorreoId()).isEqualTo(creada.getCorreoId());
        mvc.perform(get("/agenda/" + creada.getId() + "/editar").session(ana))
                .andExpect(content().string(containsString("data-origen=\"correo\"")))
                .andExpect(content().string(containsString("Ver en Gmail")));
    }

    /** Spec correo-del-cole, «Desconectar». */
    @Test
    void alDesconectarSeBorraLaContrasenaYLoCreadoSeQueda() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(excursionConAutorizacion());
        conectarConCorreos(circular("<excursion@cole.es>", "Excursión a la granja"));
        reset(fuente);

        mvc.perform(post("/correo/desconectar").session(ana).with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(post("/correo/leer").session(ana).with(csrf())).andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();

        assertThat(conexiones.findByFamiliaId(familiaDe("ana@ejemplo.es"))).isEmpty();
        verify(fuente, never()).nuevos(any(), anyString(), any(), any());
        assertThat(agendaDeAna()).hasSize(1);
        assertThat(pendientesDeAna()).hasSize(2);
    }

    /** Spec correo-del-cole, «Contraseña revocada»; spec panel-familia, «Conexión caída». */
    @Test
    void siGoogleRevocaLaContrasenaLaConexionCaeYNoSeReintenta() throws Exception {
        conectarConCorreos();
        when(fuente.nuevos(any(), anyString(), any(), any())).thenThrow(new CredencialesRechazadasException());

        mvc.perform(post("/correo/leer").session(ana).with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(post("/correo/leer").session(ana).with(csrf())).andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();

        assertThat(conexiones.findByFamiliaId(familiaDe("ana@ejemplo.es")).orElseThrow().getEstado())
                .isEqualTo(EstadoConexion.CAIDA);
        verify(fuente, times(2)).nuevos(any(), anyString(), any(), any()); // la del alta y la que falla
        mvc.perform(get("/conectores").session(ana)).andExpect(content().string(containsString("data-correo=\"caida\"")));
        mvc.perform(get("/familia").session(ana))
                .andExpect(content().string(containsString("El correo del cole ha dejado de leerse")));
    }

    /** Spec correo-del-cole, «Dar por revisado»; spec acceso, «Correo de otra familia». */
    @Test
    void unCorreoQueLaIaNoLeeQuedaPorRevisarYSoloSuFamiliaLoDaPorRevisado() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenThrow(new IaNoDisponibleException("caída"));
        CorreoEntrante circular = circular("<funcion@cole.es>", "Función de Navidad");
        conectarConCorreos(circular);
        when(fuente.nuevos(any(), eq("Colegio"), any(), any())).thenReturn(new Lote(List.of(), new Marca(1, 10)));
        when(fuente.uno(any(), eq("Colegio"), eq("<funcion@cole.es>"))).thenReturn(java.util.Optional.of(circular));
        mvc.perform(post("/correo/leer").session(ana).with(csrf()));
        mvc.perform(post("/correo/leer").session(ana).with(csrf()));
        em.flush();
        em.clear();

        CorreoLeido funcion = correos.findByFamiliaIdAndMensajeId(familiaDe("ana@ejemplo.es"), "<funcion@cole.es>")
                .orElseThrow();
        assertThat(funcion.getEstado()).isEqualTo(EstadoCorreo.POR_REVISAR);
        assertThat(funcion.getIntentos()).isEqualTo(3);
        mvc.perform(get("/familia").session(ana))
                .andExpect(content().string(containsString("Tienes un correo del cole por revisar.")));

        MockHttpSession bea = familia("Bea", "bea@ejemplo.es");
        mvc.perform(post("/correo/" + funcion.getId() + "/revisado").session(bea).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/conectores").session(bea)).andExpect(content().string(not(containsString("Función de Navidad"))));

        mvc.perform(post("/correo/" + funcion.getId() + "/revisado").session(ana).with(csrf()))
                .andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();
        assertThat(correos.findById(funcion.getId()).orElseThrow().getEstado()).isEqualTo(EstadoCorreo.REVISADO);
        verify(ia, times(3)).extraer(any(), anyList(), anyList(), anyList());
        assertThat(agendaDeAna()).isEmpty();
    }

    private CorreoEntrante deHaceDias(int dias) {
        return new CorreoEntrante(10 - dias, "<hace" + dias + "@cole.es>", Instant.now().minus(Duration.ofDays(dias)),
                "Correo de hace " + dias + " días", "Nada que apuntar.", List.of(), "https://mail.google.com/x");
    }

    private List<String> leidosDeAna() {
        return correos.findByFamiliaIdOrderByFechaDescIdDesc(familiaDe("ana@ejemplo.es"), Pageable.unpaged())
                .stream().map(CorreoLeido::getMensajeId).toList();
    }

    /** Spec correo-del-cole, «Primera lectura»: la última semana y solo los más recientes (aquí, 2). */
    @Test
    void laPrimeraLecturaEsDeUnaSemanaYSoloLosMasRecientes() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(new Extraccion(List.of(), List.of(), true));

        conectarConCorreos(deHaceDias(3), deHaceDias(1), deHaceDias(2));

        ArgumentCaptor<Instant> desde = ArgumentCaptor.forClass(Instant.class);
        verify(fuente).nuevos(any(), eq("Colegio"), isNull(), desde.capture());
        assertThat(Duration.between(desde.getValue(), Instant.now()).toDays()).isEqualTo(7);
        assertThat(leidosDeAna()).containsExactly("<hace1@cole.es>", "<hace2@cole.es>");
    }

    /** Spec correo-del-cole, «Primera lectura de un buzón VIP»: 30 días y más correos (aquí, 3). */
    @Test
    void unBuzonVipLeeUnMesYMasCorreos() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(new Extraccion(List.of(), List.of(), true));

        conectarConCorreos("VIP@gmail.com", deHaceDias(3), deHaceDias(1), deHaceDias(2), deHaceDias(20));

        ArgumentCaptor<Instant> desde = ArgumentCaptor.forClass(Instant.class);
        verify(fuente).nuevos(any(), eq("Colegio"), isNull(), desde.capture());
        assertThat(Duration.between(desde.getValue(), Instant.now()).toDays()).isEqualTo(30);
        assertThat(leidosDeAna()).containsExactly("<hace1@cole.es>", "<hace2@cole.es>", "<hace3@cole.es>");
    }

    /**
     * Spec hijos, «Pistas de Lucía»; spec correo-del-cole, «Lo que queda de un correo», «Correos de la profesora de
     * Mario» y «Borrar una regla»; spec acceso, «Regla de otra familia»: pistas, remitente y reglas de punta a punta.
     */
    @Test
    void lasReglasPorRemitenteMandanEnLasSiguientesLecturas() throws Exception {
        mvc.perform(post("/hijos").session(ana).with(csrf())
                        .param("nombre", "Mario").param("fechaNacimiento", "2017-05-10").param("color", "AZUL")
                        .param("curso", " 5º A de Primaria ").param("tutor", ""))
                .andExpect(status().is3xxRedirection());
        Long familia = familiaDe("ana@ejemplo.es");
        Hijo mario = em.createQuery("select h from Hijo h where h.familiaId = :f and h.nombre = 'Mario'", Hijo.class)
                .setParameter("f", familia).getSingleResult();
        assertThat(mario.getCurso()).isEqualTo("5º A de Primaria");
        assertThat(mario.getTutor()).isNull();

        Cosa paraLucia = new Cosa("agenda", "Celebración de Navidad", "COLE", excursion.toString(), null, null,
                List.of("Lucía"), List.of(), null, null);
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(new Extraccion(List.of(paraLucia), List.of(), false));
        conectarConCorreos(new CorreoEntrante(10, "<religion1@cole.es>", Instant.now(), "Religión",
                "Celebración el día que dice.", List.of(), "https://mail.google.com/x", List.of(), "profe.mario@cole.es"));
        CorreoLeido primero = correos.findByFamiliaIdAndMensajeId(familia, "<religion1@cole.es>").orElseThrow();
        assertThat(primero.getRemitente()).isEqualTo("profe.mario@cole.es");
        assertThat(agendaDeAna().getFirst().getHijos()).extracting(Hijo::getNombre).containsExactly("Lucía");

        mvc.perform(get("/conectores").session(ana))
                .andExpect(content().string(containsString("De profe.mario@cole.es")));
        mvc.perform(post("/correo/{id}/regla", primero.getId()).session(ana).with(csrf())
                        .param("hijos", mario.getId().toString()))
                .andExpect(redirectedUrl("/conectores"));
        mvc.perform(get("/familia/ajustes").session(ana))
                .andExpect(content().string(containsString("profe.mario@cole.es")));

        Long regla = em.createQuery("select r.id from ReglaRemitente r where r.familiaId = :f", Long.class)
                .setParameter("f", familia).getSingleResult();
        MockHttpSession otra = familia("Berta", "berta@ejemplo.es");
        mvc.perform(post("/correo/reglas/{id}/borrar", regla).session(otra).with(csrf()))
                .andExpect(status().isNotFound());

        when(fuente.nuevos(any(), eq("Colegio"), any(), any())).thenReturn(new Lote(List.of(new CorreoEntrante(11,
                "<religion2@cole.es>", Instant.now(), "Religión: villancicos", "Ensayo.", List.of(),
                "https://mail.google.com/y", List.of(), "profe.mario@cole.es")), new Marca(1, 11)));
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(new Extraccion(List.of(new Cosa("agenda",
                "Ensayo de villancicos", "COLE", excursion.plusDays(1).toString(), null, null, List.of("Lucía"),
                List.of(), null, null)), List.of(), false));
        mvc.perform(post("/correo/leer").session(ana).with(csrf())).andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();
        assertThat(agendaDeAna()).filteredOn(a -> a.getTitulo().equals("Ensayo de villancicos")).singleElement()
                .satisfies(a -> assertThat(a.getHijos()).extracting(Hijo::getNombre).containsExactly("Mario"));

        mvc.perform(post("/correo/reglas/{id}/borrar", regla).session(ana).with(csrf()))
                .andExpect(redirectedUrl("/familia/ajustes"));
        mvc.perform(get("/familia/ajustes").session(ana))
                .andExpect(content().string(containsString("Todavía no hay ninguna.")));
    }

    /** Spec correo-del-cole, «Lo que queda de un correo»: los correos leídos antes se completan sin pasar por la IA. */
    @Test
    void elRemitenteDeLosCorreosYaLeidosSeCompletaSinLaIa() throws Exception {
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(new Extraccion(List.of(), List.of(), true));
        CorreoEntrante antiguo = circular("<antiguo@cole.es>", "Boletín");
        when(fuente.uno(any(), eq("Colegio"), eq("<antiguo@cole.es>"))).thenReturn(java.util.Optional.empty());
        conectarConCorreos(antiguo);
        Long familia = familiaDe("ana@ejemplo.es");
        // Leído antes de guardarse el remitente.
        em.createQuery("update CorreoLeido c set c.remitente = null where c.familiaId = :f")
                .setParameter("f", familia).executeUpdate();
        when(fuente.nuevos(any(), eq("Colegio"), any(), any())).thenReturn(new Lote(List.of(), new Marca(1, 10)));
        when(fuente.uno(any(), eq("Colegio"), eq("<antiguo@cole.es>"))).thenReturn(java.util.Optional.of(
                new CorreoEntrante(10, "<antiguo@cole.es>", Instant.now(), "Boletín", "", List.of(), null, List.of(),
                        "direccion@cole.es")));

        mvc.perform(post("/correo/leer").session(ana).with(csrf())).andExpect(status().is3xxRedirection());
        em.flush();
        em.clear();

        assertThat(correos.findByFamiliaIdAndMensajeId(familia, "<antiguo@cole.es>").orElseThrow().getRemitente())
                .isEqualTo("direccion@cole.es");
        verify(ia, times(1)).extraer(any(), anyList(), anyList(), anyList());
    }

    /**
     * Spec comedor, «Menú del mes» y «Volver a leer el correo del menú» de punta a punta: el menú se guarda en la base
     * de datos, no llena la agenda y leerlo otra vez no duplica sus días.
     */
    @Test
    void elMenuDelComedorSeGuardaSinLlenarLaAgenda() throws Exception {
        LocalDate manana = hoy.plusDays(1);
        Extraccion menu = new Extraccion(List.of(), List.of(), true, new Extraccion.Menu(null, false, List.of(
                new Extraccion.DiaMenu(hoy.toString(), "Macarrones", "Merluza", "Fruta"),
                new Extraccion.DiaMenu(manana.toString(), "Lentejas", "Pollo", "Yogur"))));
        when(ia.extraer(any(), anyList(), anyList(), anyList())).thenReturn(menu);

        conectarConCorreos(new CorreoEntrante(10, "<menu@cole.es>", Instant.now(), "Menú Diciembre y Alergias",
                "Adjunto el menú.", List.of(), "https://mail.google.com/x"));

        Long familia = familiaDe("ana@ejemplo.es");
        CorreoLeido leido = correos.findByFamiliaIdAndMensajeId(familia, "<menu@cole.es>").orElseThrow();
        assertThat(leido.getEstado()).isEqualTo(EstadoCorreo.CREADO);
        assertThat(agendaDeAna()).isEmpty();
        Map<LocalDate, ComidaDelDia> comidas = comedor.comidas(familia, hoy, manana, null);
        assertThat(comidas.get(manana).lineas()).singleElement().satisfies(l -> {
            assertThat(l.menu()).isEqualTo("General");
            assertThat(l.hijos()).extracting(HijoVista::nombre).containsExactly("Lucía");
            assertThat(l.platos()).containsExactly("Lentejas", "Pollo", "Yogur");
        });

        comedor.guardar(familia, new MenuLeido(null, false, List.of(new MenuLeido.Dia(manana, "Lentejas", "Pollo",
                "Yogur"))), leido.getId());
        em.flush();
        assertThat(em.createQuery("select count(d) from MenuDia d", Long.class).getSingleResult()).isEqualTo(2L);
    }
}
