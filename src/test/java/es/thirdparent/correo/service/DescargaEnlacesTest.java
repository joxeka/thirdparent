package es.thirdparent.correo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.config.ProveedorIa;

/**
 * Spec correo-del-cole, «Circular enlazada desde Alexia» y «Enlace a otro dominio»: la descarga de archivos
 * enlazados, contra un servidor local que hace de Alexia. Nunca se abre un servidor real.
 */
class DescargaEnlacesTest {

    private static final byte[] PDF = "%PDF-1.7 circular".getBytes();

    private HttpServer servidor;
    private String base;
    private DescargaEnlaces descarga;

    @BeforeEach
    void arrancar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/Repositorio.aspx", e -> responder(e, 200, "application/octet-stream", PDF));
        servidor.createContext("/redirige", e -> {
            e.getResponseHeaders().add("Location", "/Repositorio.aspx?token=1");
            responder(e, 302, "text/plain", new byte[0]);
        });
        servidor.createContext("/fuera", e -> {
            e.getResponseHeaders().add("Location", "http://otro.es/robado.pdf");
            responder(e, 302, "text/plain", new byte[0]);
        });
        servidor.createContext("/alexia/Repositorio.aspx", this::alexia);
        servidor.createContext("/portal", e -> responder(e, 200, "text/html", "<html>Entra</html>".getBytes()));
        servidor.createContext("/grande.pdf", e -> responder(e, 200, "application/pdf", new byte[5_000]));
        servidor.start();
        base = "http://localhost:" + servidor.getAddress().getPort();
        CorreoAjustes ajustes = new CorreoAjustes(ProveedorIa.OPENAI, "clave", "cifrado", "", "",
                Duration.ofMinutes(15), new CorreoAjustes.PrimeraLectura(7, 25, 30, 200, List.of()),
                DataSize.ofKilobytes(1), 3, new CorreoAjustes.Imap("localhost", 993, true, Duration.ofSeconds(5)),
                List.of("localhost"));
        descarga = new DescargaEnlaces(ajustes, false);
    }

    @AfterEach
    void parar() {
        servidor.stop(0);
    }

    /** Como Alexia: la primera visita da una página que se reenvía sola; el reenvío, con su cookie, da el PDF. */
    private void alexia(HttpExchange e) throws IOException {
        if (e.getRequestMethod().equals("GET")) {
            e.getResponseHeaders().add("Set-Cookie", "ASP.NET_SessionId=sesion1; path=/");
            responder(e, 200, "text/html; charset=utf-8", """
                    <html><head><script>$(function () { if ($('input[id*=hidPrimeraVez]').val() == "0") {
                    __doPostBack("devolver_fichero"); } });</script></head><body>
                    <form name="form1" method="post" action="./Repositorio.aspx?token=ab+c/d" id="form1">
                    <input type="hidden" name="__VIEWSTATE" id="__VIEWSTATE" value="v&amp;1" />
                    <input type="hidden" name="__EVENTVALIDATION" id="__EVENTVALIDATION" value="e1" />
                    <input name="hidPrimeraVez" type="hidden" id="hidPrimeraVez" value="0" />
                    <input type="text" name="buscar" value="no" />
                    </form></body></html>
                    """.getBytes());
            return;
        }
        String cuerpo = new String(e.getRequestBody().readAllBytes());
        String cookie = e.getRequestHeaders().getFirst("Cookie");
        if (cuerpo.contains("__EVENTTARGET=devolver_fichero") && cuerpo.contains("__VIEWSTATE=v%261")
                && cuerpo.contains("hidPrimeraVez=0") && !cuerpo.contains("buscar=")
                && "token=ab+c/d".equals(e.getRequestURI().getRawQuery())
                && cookie != null && cookie.contains("sesion1")) {
            e.getResponseHeaders().add("Content-Disposition", "attachment; filename*=UTF-8''Circular.pdf");
            responder(e, 200, "application/pdf", PDF);
        } else {
            responder(e, 400, "text/plain", "mal".getBytes());
        }
    }

    /** Spec correo-del-cole, «Circular enlazada desde Alexia»: el PDF llega tras el reenvío de la página. */
    @Test
    void completaElReenvioDeAlexiaParaObtenerElPdf() {
        DescargaEnlaces.Descargas d = descarga.descargar(List.of(
                new Enlace("Circular One-to-One.pdf", base + "/alexia/Repositorio.aspx?token=ab+c/d")));

        assertThat(d.fallidos()).isEmpty();
        assertThat(d.adjuntos()).singleElement().satisfies(a -> {
            assertThat(a.nombre()).isEqualTo("Circular One-to-One.pdf");
            assertThat(a.esPdf()).isTrue();
            assertThat(a.datos()).isEqualTo(PDF);
        });
    }

    private static void responder(HttpExchange e, int estado, String tipo, byte[] cuerpo) throws IOException {
        e.getResponseHeaders().add("Content-Type", tipo);
        e.sendResponseHeaders(estado, cuerpo.length == 0 ? -1 : cuerpo.length);
        try (OutputStream salida = e.getResponseBody()) {
            salida.write(cuerpo);
        }
    }

    /** Spec correo-del-cole, «Circular enlazada desde Alexia». */
    @Test
    void descargaElPdfAunqueVengaComoBinarioYTrasUnaRedireccion() {
        DescargaEnlaces.Descargas d = descarga.descargar(List.of(
                new Enlace("Circular Navidad.pdf", base + "/redirige")));

        assertThat(d.fallidos()).isEmpty();
        assertThat(d.adjuntos()).singleElement().satisfies(a -> {
            assertThat(a.nombre()).isEqualTo("Circular Navidad.pdf");
            assertThat(a.esPdf()).isTrue();
            assertThat(a.seEnvia()).isTrue();
            assertThat(a.datos()).isEqualTo(PDF);
        });
    }

    /** Spec correo-del-cole, «Enlace a otro dominio»: tampoco tras una redirección. */
    @Test
    void noSigueUnaRedireccionAOtroDominio() {
        DescargaEnlaces.Descargas d = descarga.descargar(List.of(new Enlace("Circular.pdf", base + "/fuera")));

        assertThat(d.adjuntos()).isEmpty();
        assertThat(d.fallidos()).containsExactly("Circular.pdf");
    }

    @Test
    void unaPaginaWebSeDescartaSinAvisar() {
        DescargaEnlaces.Descargas d = descarga.descargar(List.of(new Enlace("Entrar en Alexia", base + "/portal")));

        assertThat(d.adjuntos()).isEmpty();
        assertThat(d.fallidos()).isEmpty();
    }

    @Test
    void unArchivoQueNoEstaQuedaComoFallidoYUnoGrandeNoSeLee() {
        DescargaEnlaces.Descargas d = descarga.descargar(List.of(new Enlace("Menú.pdf", base + "/no-existe"),
                new Enlace("Grande.pdf", base + "/grande.pdf")));

        assertThat(d.fallidos()).containsExactly("Menú.pdf");
        assertThat(d.adjuntos()).singleElement().satisfies(a -> {
            assertThat(a.esPdf()).isTrue();
            assertThat(a.datos()).isNull();
        });
    }

    @Test
    void soloSeRecogenEnlacesHttpsDeLosDominiosPermitidos() {
        List<Enlace> enlaces = EnlacesDeArchivos.buscar(
                "<a href=\"https://web2.alexiaedu.com/a.aspx?t=1\">Circular.pdf</a>"
                        + "<a href=\"https://alexiaedu.com.malo.es/b.pdf\">Falso</a>"
                        + "<a href=\"https://otro.es/c.pdf\">Otro</a>",
                "Y en texto: https://web2.alexiaedu.com/d.aspx?t=2 y http://web2.alexiaedu.com/e.pdf",
                List.of("alexiaedu.com"));

        assertThat(enlaces).extracting(Enlace::url).containsExactly("https://web2.alexiaedu.com/a.aspx?t=1",
                "https://web2.alexiaedu.com/d.aspx?t=2");
        assertThat(enlaces.getFirst().nombre()).isEqualTo("Circular.pdf");
        assertThat(enlaces.getFirst().toString()).doesNotContain("t=1");
    }
}
