package es.thirdparent.correo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Properties;

import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import jakarta.activation.DataHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.util.unit.DataSize;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;

import es.thirdparent.common.config.RelojConfig;
import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.config.ProveedorIa;
import es.thirdparent.correo.service.Adjunto;
import es.thirdparent.correo.service.Buzon;
import es.thirdparent.correo.service.CorreoEntrante;
import es.thirdparent.correo.service.CredencialesRechazadasException;
import es.thirdparent.correo.service.ImapGmailFuente;
import es.thirdparent.correo.service.Lote;

/**
 * Spec correo-del-cole, «Correo de otra etiqueta» y «Contraseña rechazada» (la parte de Gmail): la fuente IMAP contra
 * un servidor en memoria (GreenMail). Nunca se conecta a un buzón real.
 */
class ImapGmailFuenteTest {

    private static final String DIRECCION = "jc@ejemplo.es";
    private static final String CLAVE = "abcdabcdabcdabcd";

    @RegisterExtension
    static final GreenMailExtension IMAP = new GreenMailExtension(ServerSetupTest.IMAP)
            .withConfiguration(GreenMailConfiguration.aConfig().withUser(DIRECCION, DIRECCION, CLAVE))
            .withPerMethodLifecycle(true);

    private final CorreoAjustes ajustes = new CorreoAjustes(ProveedorIa.OPENAI, "clave-ia", "clave-cifrado", "modelo",
            "http://localhost", Duration.ofMinutes(15), new CorreoAjustes.PrimeraLectura(7, 25, 30, 200, List.of()),
            DataSize.ofKilobytes(100), 3,
            new CorreoAjustes.Imap("127.0.0.1", ServerSetupTest.IMAP.getPort(), false, Duration.ofSeconds(5)),
            List.of("alexiaedu.com"));
    private final ImapGmailFuente fuente = new ImapGmailFuente(ajustes, Clock.system(RelojConfig.ZONA));
    private final Buzon buzon = new Buzon(DIRECCION, CLAVE);
    private final Session sesion = Session.getInstance(new Properties());
    private final Instant ayer = Instant.now().minus(Duration.ofDays(1));

    @BeforeEach
    void etiquetas() throws Exception {
        crearCarpeta("Colegio");
        crearCarpeta("Otros");
    }

    @Test
    void listaLasEtiquetasSinLaBandejaDeEntrada() {
        assertThat(fuente.etiquetas(buzon)).containsExactly("Colegio", "Otros");
    }

    /** Spec correo-del-cole, «Correo de otra etiqueta»; y no cambia ninguna marca del buzón. */
    @Test
    void soloLeeLaEtiquetaElegidaYNoMarcaNadaComoLeido() throws Exception {
        guardar("Colegio", correo("<a@cole.es>", "Excursión a la granja", "El 16 de diciembre vamos a la granja."));
        guardar("Otros", correo("<b@otro.es>", "Oferta", "Nada que ver."));
        guardar("INBOX", correo("<c@otro.es>", "Hola", "Tampoco."));

        Lote lote = fuente.nuevos(buzon, "Colegio", null, ayer);

        assertThat(lote.correos()).extracting(CorreoEntrante::mensajeId).containsExactly("<a@cole.es>");
        CorreoEntrante leido = lote.correos().getFirst();
        assertThat(leido.asunto()).isEqualTo("Excursión a la granja");
        assertThat(leido.texto()).contains("16 de diciembre");
        assertThat(leido.enlace()).isEqualTo(
                "https://mail.google.com/mail/?authuser=jc%40ejemplo.es#search/rfc822msgid%3Aa%40cole.es");
        assertThat(marcas("Colegio").contains(Flags.Flag.SEEN)).isFalse();
    }

    /** Spec correo-del-cole, «Correo nuevo» (la parte de Gmail): se sigue por UID y no se repite lo leído. */
    @Test
    void sigueDesdeElUltimoCorreoLeido() throws Exception {
        guardar("Colegio", correo("<a@cole.es>", "Uno", "Primero."));
        Lote primera = fuente.nuevos(buzon, "Colegio", null, ayer);
        guardar("Colegio", correo("<b@cole.es>", "Dos", "Segundo."));

        Lote segunda = fuente.nuevos(buzon, "Colegio", primera.marca(), ayer);
        Lote tercera = fuente.nuevos(buzon, "Colegio", segunda.marca(), ayer);

        assertThat(segunda.correos()).extracting(CorreoEntrante::mensajeId).containsExactly("<b@cole.es>");
        assertThat(tercera.correos()).isEmpty();
        assertThat(tercera.marca()).isEqualTo(segunda.marca());
    }

    /** Spec correo-del-cole, «Contraseña rechazada» y «Contraseña revocada» (la parte de Gmail). */
    @Test
    void unaContrasenaQueNoValeSeRechaza() {
        assertThatThrownBy(() -> fuente.etiquetas(new Buzon(DIRECCION, "otra-clave")))
                .isInstanceOf(CredencialesRechazadasException.class);
        assertThatThrownBy(() -> fuente.nuevos(new Buzon(DIRECCION, "otra-clave"), "Colegio", null, ayer))
                .isInstanceOf(CredencialesRechazadasException.class);
    }

    /** El HTML se pasa a texto; los adjuntos grandes no se leen. */
    @Test
    void leeElHtmlYLosAdjuntosConTopeDeTamano() throws Exception {
        MimeMessage m = new MimeMessage(sesion);
        m.setFrom(new InternetAddress("cole@cole.es"));
        m.setSubject("Circular");
        m.setHeader("Message-ID", "<circular@cole.es>");
        MimeMultipart partes = new MimeMultipart();
        MimeBodyPart html = new MimeBodyPart();
        html.setContent("<html><style>p{color:red}</style><p>Excursi&oacute;n el <b>16</b></p><p>Hasta pronto</p></html>",
                "text/html; charset=UTF-8");
        partes.addBodyPart(html);
        partes.addBodyPart(adjunto("autorizacion.pdf", "application/pdf", 2_000));
        partes.addBodyPart(adjunto("lista.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", 2_000));
        partes.addBodyPart(adjunto("enorme.pdf", "application/pdf", 200_000));
        m.setContent(partes);
        guardar("Colegio", m);

        CorreoEntrante leido = fuente.nuevos(buzon, "Colegio", null, ayer).correos().getFirst();

        assertThat(leido.texto()).isEqualTo("Excursión el 16\nHasta pronto");
        assertThat(leido.adjuntos()).extracting(Adjunto::nombre)
                .containsExactly("autorizacion.pdf", "lista.xlsx", "enorme.pdf");
        assertThat(leido.adjuntos().get(0).seEnvia()).isTrue();
        assertThat(leido.adjuntos().get(1).seEnvia()).isFalse();
        assertThat(leido.adjuntos().get(2).datos()).isNull();
        assertThat(leido.adjuntos().get(2).tamano()).isEqualTo(200_000);
    }

    /** Spec correo-del-cole, «Circular enlazada desde Alexia» y «Enlace a otro dominio» (qué enlaces se recogen). */
    @Test
    void recogeLosEnlacesAArchivosDeAlexiaYNingunoMas() throws Exception {
        MimeMessage m = new MimeMessage(sesion);
        m.setFrom(new InternetAddress("info@cole.es"));
        m.setSubject("Nota informativa");
        m.setHeader("Message-ID", "<alexia@cole.es>");
        m.setContent("<table><tr><td><a href='https://web2.alexiaedu.com/ACWeb/paginas/publicas/Repositorio.aspx?"
                + "token=abc&amp;x=1' title='Circular Navidad.pdf'>Circular Navidad.pdf<img src='attach.png'></a>"
                + "</td></tr></table><p>Adjunto remitimos circular.</p>"
                + "<a href=\"https://otro.es/archivo.pdf\">Otro</a>"
                + "<a href=\"http://web2.alexiaedu.com/sin-cifrar.pdf\">Sin cifrar</a>",
                "text/html; charset=UTF-8");
        guardar("Colegio", m);

        CorreoEntrante leido = fuente.nuevos(buzon, "Colegio", null, ayer).correos().getFirst();

        assertThat(leido.enlaces()).singleElement().satisfies(e -> {
            assertThat(e.nombre()).isEqualTo("Circular Navidad.pdf");
            assertThat(e.url()).isEqualTo(
                    "https://web2.alexiaedu.com/ACWeb/paginas/publicas/Repositorio.aspx?token=abc&x=1");
        });
        assertThat(leido.texto()).contains("Adjunto remitimos circular.");
    }

    @Test
    void encuentraUnCorreoPorSuIdentificador() throws Exception {
        guardar("Colegio", correo("<a@cole.es>", "Uno", "Primero."));
        guardar("Colegio", correo("<b@cole.es>", "Dos", "Segundo."));

        assertThat(fuente.uno(buzon, "Colegio", "<b@cole.es>")).get()
                .extracting(CorreoEntrante::asunto).isEqualTo("Dos");
        assertThat(fuente.uno(buzon, "Colegio", "<z@cole.es>")).isEmpty();
    }

    private MimeMessage correo(String id, String asunto, String texto) throws Exception {
        MimeMessage m = new MimeMessage(sesion);
        m.setFrom(new InternetAddress("cole@cole.es"));
        m.setSubject(asunto, "UTF-8");
        m.setText(texto, "UTF-8");
        m.setHeader("Message-ID", id);
        return m;
    }

    private static MimeBodyPart adjunto(String nombre, String tipo, int bytes) throws Exception {
        MimeBodyPart parte = new MimeBodyPart();
        parte.setDataHandler(new DataHandler(new ByteArrayDataSource(new byte[bytes], tipo)));
        parte.setFileName(nombre);
        parte.setDisposition(MimeBodyPart.ATTACHMENT);
        return parte;
    }

    private Store conectar() throws Exception {
        Store store = sesion.getStore("imap");
        store.connect("127.0.0.1", ServerSetupTest.IMAP.getPort(), DIRECCION, CLAVE);
        return store;
    }

    private void crearCarpeta(String nombre) throws Exception {
        try (Store store = conectar()) {
            Folder f = store.getFolder(nombre);
            if (!f.exists()) {
                f.create(Folder.HOLDS_MESSAGES);
            }
        }
    }

    private void guardar(String carpeta, MimeMessage m) throws Exception {
        String id = m.getMessageID();
        m.saveChanges(); // saveChanges pone un Message-ID nuevo: se recupera el del correo
        m.setHeader("Message-ID", id);
        try (Store store = conectar()) {
            Folder f = store.getFolder(carpeta);
            f.appendMessages(new Message[] {m});
        }
    }

    private Flags marcas(String carpeta) throws Exception {
        try (Store store = conectar(); Folder f = store.getFolder(carpeta)) {
            f.open(Folder.READ_ONLY);
            return f.getMessage(1).getFlags();
        }
    }
}
