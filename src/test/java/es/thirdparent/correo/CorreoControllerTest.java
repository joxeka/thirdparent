package es.thirdparent.correo;

import static es.thirdparent.common.web.SesionDePrueba.FAMILIA;
import static es.thirdparent.common.web.SesionDePrueba.sesion;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.common.web.NoEncontradoException;
import es.thirdparent.common.web.SesionDePrueba;
import es.thirdparent.correo.controller.CorreoController;
import es.thirdparent.correo.dto.CorreoVista;
import es.thirdparent.correo.dto.EstadoBuzon;
import es.thirdparent.correo.model.EstadoCorreo;
import es.thirdparent.correo.service.CorreoService;
import es.thirdparent.correo.service.CredencialesRechazadasException;
import es.thirdparent.correo.service.LecturaCorreoService;

/**
 * Spec correo-del-cole, «Sin clave de IA», «Qué se va a leer», «Contraseña oculta», «Contraseña rechazada»,
 * «Conectar y elegir la etiqueta», «Desconectar» y «Dar por revisado» (la página); spec acceso, «Correo de otra
 * familia» (la respuesta). Los servicios son dobles: el efecto se prueba en CorreoIT.
 */
@WebMvcTest(CorreoController.class)
@Import({SeguridadConfig.class, SesionDePrueba.class})
class CorreoControllerTest {

    private static final EstadoBuzon CONECTADO = new EstadoBuzon("jc@gmail.com", "Colegio", false,
            LocalDateTime.of(2026, 12, 14, 9, 0));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CorreoService correoService;

    @MockitoBean
    private LecturaCorreoService lectura;

    /** Spec correo-del-cole, «Sin clave de IA». */
    @Test
    void sinClaveDeIaNoHayFormulario() throws Exception {
        when(correoService.disponible()).thenReturn(false);

        mvc.perform(get("/conectores").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("todavía no está disponible")))
                .andExpect(content().string(not(containsString("action=\"/correo/conectar\""))));
        mvc.perform(post("/correo/conectar").with(sesion()).with(csrf())
                        .param("direccion", "jc@gmail.com").param("contrasena", "abcd"))
                .andExpect(status().isNotFound());
        verify(correoService, never()).conectar(eq(FAMILIA), anyString(), anyString());
    }

    /** Spec correo-del-cole, «Qué se va a leer»: el aviso va antes del formulario. */
    @Test
    void antesDeConectarExplicaQueSeLeeYQueSeEnvia() throws Exception {
        when(correoService.disponible()).thenReturn(true);

        String html = mvc.perform(get("/conectores").with(sesion())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        int aviso = html.indexOf("data-correo=\"aviso-previo\"");
        int formulario = html.indexOf("action=\"/correo/conectar\"");
        org.assertj.core.api.Assertions.assertThat(aviso).isPositive().isLessThan(formulario);
        org.assertj.core.api.Assertions.assertThat(html.substring(aviso, formulario))
                .contains("permite leer <strong>todo</strong> tu buzón")
                .contains("solo leerá la etiqueta que elijas")
                .contains("se envían al servicio de IA");
    }

    /** Spec correo-del-cole, «Contraseña oculta». */
    @Test
    void conBuzonConectadoMuestraDireccionYEtiquetaSinContrasena() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        when(correoService.buzon(FAMILIA)).thenReturn(Optional.of(CONECTADO));

        mvc.perform(get("/conectores").with(sesion()))
                .andExpect(content().string(containsString("jc@gmail.com")))
                .andExpect(content().string(containsString(">Colegio<")))
                .andExpect(content().string(not(containsString("type=\"password\""))))
                .andExpect(content().string(containsString("action=\"/correo/leer\"")))
                .andExpect(content().string(containsString("action=\"/correo/desconectar\"")));
    }

    /** Spec correo-del-cole, «Leyendo»: mientras se lee, la página lo dice y avisa al terminar sin recargarse. */
    @Test
    void mientrasLeeLaPaginaAvisaAlTerminarSinRecargarse() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        when(correoService.buzon(FAMILIA)).thenReturn(Optional.of(CONECTADO));
        when(lectura.leyendo(FAMILIA)).thenReturn(true);

        mvc.perform(get("/conectores").with(sesion()))
                .andExpect(content().string(containsString("Leyendo ahora")))
                .andExpect(content().string(containsString("role=\"status\" data-correo=\"terminado\"")))
                .andExpect(content().string(containsString("/js/correo.js")))
                .andExpect(content().string(not(containsString("http-equiv=\"refresh\""))));

        when(lectura.leyendo(FAMILIA)).thenReturn(false);
        mvc.perform(get("/conectores").with(sesion()))
                .andExpect(content().string(not(containsString("/js/correo.js"))))
                .andExpect(content().string(not(containsString("data-leyendo"))));
    }

    /** Spec correo-del-cole, «Contraseña rechazada»: vuelve al formulario con el aviso y sin la contraseña. */
    @Test
    void siGoogleRechazaLosDatosVuelveAlFormularioConAviso() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        doThrow(new CredencialesRechazadasException()).when(correoService)
                .conectar(FAMILIA, "jc@gmail.com", "mala-clave-secreta");

        mvc.perform(post("/correo/conectar").with(sesion()).with(csrf())
                        .param("direccion", "jc@gmail.com").param("contrasena", "mala-clave-secreta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Google no ha aceptado los datos")))
                .andExpect(content().string(containsString("value=\"jc@gmail.com\"")))
                .andExpect(content().string(not(containsString("mala-clave-secreta"))));
    }

    /** Spec correo-del-cole, «Conectar y elegir la etiqueta». */
    @Test
    void conectaYDespuesSeEligeUnaEtiquetaDelBuzon() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        when(correoService.buzon(FAMILIA)).thenReturn(Optional.of(new EstadoBuzon("jc@gmail.com", null, false, null)));
        when(correoService.etiquetas(FAMILIA)).thenReturn(List.of("Colegio", "Cole/Lucía"));

        mvc.perform(post("/correo/conectar").with(sesion()).with(csrf())
                        .param("direccion", "jc@gmail.com").param("contrasena", "abcd efgh ijkl mnop"))
                .andExpect(redirectedUrl("/correo/etiqueta"));
        verify(correoService).conectar(FAMILIA, "jc@gmail.com", "abcd efgh ijkl mnop");

        mvc.perform(get("/correo/etiqueta").with(sesion()))
                .andExpect(content().string(containsString("value=\"Colegio\"")))
                .andExpect(content().string(containsString("value=\"Cole/Luc")));

        mvc.perform(post("/correo/etiqueta").with(sesion()).with(csrf()).param("etiqueta", "Colegio"))
                .andExpect(redirectedUrl("/conectores"));
        verify(correoService).elegirEtiqueta(FAMILIA, "Colegio");
        verify(lectura).leerEnSegundoPlano(FAMILIA);
    }

    /** Spec correo-del-cole, «Desconectar» (el botón); toda escritura lleva CSRF. */
    @Test
    void desconectarPideCsrf() throws Exception {
        mvc.perform(post("/correo/desconectar").with(sesion())).andExpect(status().isForbidden());
        verify(correoService, never()).desconectar(FAMILIA);

        mvc.perform(post("/correo/desconectar").with(sesion()).with(csrf())).andExpect(redirectedUrl("/conectores"));
        verify(correoService).desconectar(FAMILIA);
    }

    private static final CorreoVista FUNCION = new CorreoVista(5L, "Función de Navidad",
            LocalDateTime.of(2026, 12, 10, 8, 0), "https://mail.google.com/mail/u/x", EstadoCorreo.POR_REVISAR,
            List.of(), List.of("Falta la fecha límite de «Disfraz de pastor»."),
            List.of(new CorreoVista.SugerenciaVista(0, false, "Disfraz de pastor")), "ampa@cole.es");

    private static final CorreoVista GRANJA = new CorreoVista(9L, "Excursión a la granja",
            LocalDateTime.of(2026, 12, 3, 8, 0), "https://mail.google.com/mail/u/y", EstadoCorreo.CREADO,
            List.of("Excursión a la granja (16 de diciembre)"), List.of("La merienda ya estaba apuntada."), List.of(),
            "profe.mario@cole.es");

    /** Spec correo-del-cole, «Correos por revisar en una lista» y «Dar por revisado» (la página). */
    @Test
    void losCorreosPorRevisarSeListanConSuMotivoYDarPorRevisado() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        when(correoService.buzon(FAMILIA)).thenReturn(Optional.of(CONECTADO));
        when(correoService.porRevisar(FAMILIA)).thenReturn(List.of(FUNCION));

        mvc.perform(get("/conectores").with(sesion()))
                .andExpect(content().string(containsString("Función de Navidad")))
                .andExpect(content().string(containsString("Falta la fecha límite")))
                .andExpect(content().string(containsString("1 por apuntar")))
                .andExpect(content().string(containsString("href=\"/correo/5/revision\"")))
                .andExpect(content().string(containsString("data-detalle=\"/correo/5/revision?ventana=true\"")))
                .andExpect(content().string(containsString("action=\"/correo/5/revisado\"")))
                .andExpect(content().string(containsString("<dialog class=\"det\" id=\"detalle\"")));

        mvc.perform(post("/correo/5/revisado").with(sesion()).with(csrf())).andExpect(redirectedUrl("/conectores"));
        verify(correoService).darPorRevisado(FAMILIA, 5L);
    }

    /** Spec correo-del-cole, «Ver un correo por revisar» y «Apuntar lo que faltaba» (la ventana). */
    @Test
    void unCorreoPorRevisarEnLaVentana() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        when(correoService.revision(FAMILIA, 5L)).thenReturn(FUNCION);

        mvc.perform(get("/correo/5/revision").param("ventana", "true").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<html"))))
                .andExpect(content().string(containsString("id=\"detalle-titulo\"")))
                .andExpect(content().string(containsString("Por qué no lo he apuntado")))
                .andExpect(content().string(containsString("Falta la fecha límite")))
                .andExpect(content().string(containsString("De ampa@cole.es")))
                .andExpect(content().string(containsString("href=\"https://mail.google.com/mail/u/x\"")))
                .andExpect(content().string(containsString("href=\"/pendientes/nuevo?correo=5&amp;sugerencia=0\"")))
                .andExpect(content().string(containsString("href=\"/agenda/nueva?correo=5\"")))
                .andExpect(content().string(containsString("href=\"/pendientes/nuevo?correo=5\"")))
                .andExpect(content().string(containsString("action=\"/correo/5/reintentar\"")))
                .andExpect(content().string(containsString("action=\"/correo/5/revisado\" method=\"post\" data-cierra")));
    }

    /** Spec correo-del-cole, «Ver un correo por revisar»: sin JavaScript se abre en su página. */
    @Test
    void unCorreoPorRevisarEnSuPagina() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        when(correoService.revision(FAMILIA, 5L)).thenReturn(FUNCION);

        mvc.perform(get("/correo/5/revision").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<html")))
                .andExpect(content().string(containsString("Volver a Conectores")))
                .andExpect(content().string(containsString("Función de Navidad")))
                .andExpect(content().string(containsString("action=\"/correo/5/revisado\"")));
    }

    /** Spec correo-del-cole, «Historial plegado»: los últimos correos salen plegados, una fila por correo. */
    @Test
    void elHistorialSalePlegadoConUnaFilaPorCorreo() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        when(correoService.buzon(FAMILIA)).thenReturn(Optional.of(CONECTADO));
        when(correoService.historial(FAMILIA)).thenReturn(List.of(GRANJA));

        mvc.perform(get("/conectores").with(sesion()))
                .andExpect(content().string(containsString("<details class=\"correo__historial\" data-correo=\"historial\">")))
                .andExpect(content().string(containsString("Últimos correos leídos")))
                .andExpect(content().string(containsString("Excursión a la granja")))
                .andExpect(content().string(containsString("data-detalle=\"/correo/9?ventana=true\"")))
                .andExpect(content().string(containsString(" · 1 cosa")));
    }

    /** Spec correo-del-cole, «Ver un correo leído»: en la ventana, lo apuntado y las notas, sin acciones. */
    @Test
    void unCorreoLeidoEnLaVentana() throws Exception {
        when(correoService.disponible()).thenReturn(true);
        when(correoService.correo(FAMILIA, 9L)).thenReturn(GRANJA);

        mvc.perform(get("/correo/9").param("ventana", "true").with(sesion()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Correo leído")))
                .andExpect(content().string(containsString("Lo que he apuntado")))
                .andExpect(content().string(containsString("Excursión a la granja (16 de diciembre)")))
                .andExpect(content().string(containsString("Notas")))
                .andExpect(content().string(containsString("href=\"/correo/9/regla\"")))
                .andExpect(content().string(not(containsString("/correo/9/revisado"))))
                .andExpect(content().string(not(containsString("Revisar y apuntar"))));

        when(correoService.correo(FAMILIA, 77L)).thenThrow(new NoEncontradoException());
        mvc.perform(get("/correo/77").param("ventana", "true").with(sesion())).andExpect(status().isNotFound());
    }

    /** Spec acceso, «Correo de otra familia»: un correo que no es de la familia responde 404. */
    @Test
    void unCorreoDeOtraFamiliaNoExiste() throws Exception {
        doThrow(new NoEncontradoException()).when(correoService).darPorRevisado(FAMILIA, 77L);

        mvc.perform(post("/correo/77/revisado").with(sesion()).with(csrf())).andExpect(status().isNotFound());

        when(correoService.disponible()).thenReturn(true);
        when(correoService.revision(FAMILIA, 77L)).thenThrow(new NoEncontradoException());
        mvc.perform(get("/correo/77/revision").param("ventana", "true").with(sesion())).andExpect(status().isNotFound());
    }
}
