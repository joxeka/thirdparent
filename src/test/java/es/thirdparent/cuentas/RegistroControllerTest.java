package es.thirdparent.cuentas;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.common.config.SeguridadConfig;
import es.thirdparent.cuentas.controller.LoginController;
import es.thirdparent.cuentas.controller.RegistroController;
import es.thirdparent.cuentas.service.CorreoYaRegistradoException;
import es.thirdparent.cuentas.service.RegistroService;
import es.thirdparent.cuentas.service.UsuariosDetailsService;

/** Spec cuentas y acceso: formulario de registro y página de inicio de sesión, sin base de datos. */
@WebMvcTest({RegistroController.class, LoginController.class})
@Import(SeguridadConfig.class)
class RegistroControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RegistroService registroService;

    @MockitoBean
    private UsuariosDetailsService usuariosDetailsService;

    /** Spec cuentas, «Formulario de registro»; spec acceso, «Registro sin sesión». */
    @Test
    void formularioConLosCuatroDatosSinSesion() throws Exception {
        mvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"nombre\"")))
                .andExpect(content().string(containsString("name=\"correo\"")))
                .andExpect(content().string(containsString("name=\"contrasena\"")))
                .andExpect(content().string(containsString("name=\"aceptaPrivacidad\"")))
                .andExpect(content().string(not(containsString("type=\"date\""))));
    }

    /** Spec cuentas, «Contraseña corta». */
    @Test
    void contrasenaCortaVuelveAlFormularioSinLaContrasena() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Ana").param("correo", "ana@ejemplo.es")
                        .param("contrasena", "corta123").param("aceptaPrivacidad", "true"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registro", "contrasena"))
                .andExpect(content().string(containsString("value=\"Ana\"")))
                .andExpect(content().string(containsString("value=\"ana@ejemplo.es\"")))
                .andExpect(content().string(not(containsString("corta123"))));
        verify(registroService, never()).registrar(any());
    }

    /** Spec cuentas, «Sin aceptar la privacidad». */
    @Test
    void sinAceptarLaPrivacidadNoSeCreaLaCuenta() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Ana").param("correo", "ana@ejemplo.es")
                        .param("contrasena", "una-clave-larga"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registro", "aceptaPrivacidad"));
        verify(registroService, never()).registrar(any());
    }

    /** Spec cuentas, «Correo repetido con otras mayúsculas»: el aviso ofrece entrar. */
    @Test
    void correoRepetidoOfreceEntrar() throws Exception {
        when(registroService.registrar(any())).thenThrow(new CorreoYaRegistradoException());
        mvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Ana").param("correo", " Ana@Ejemplo.es ")
                        .param("contrasena", "una-clave-larga").param("aceptaPrivacidad", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ya hay una cuenta con ese correo.")))
                .andExpect(content().string(containsString("href=\"/login\">Entra con ella")))
                .andExpect(content().string(not(containsString("una-clave-larga"))));
    }

    /** Spec acceso, «Escritura sin token». */
    @Test
    void registroSinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(post("/registro")
                        .param("nombre", "Ana").param("correo", "ana@ejemplo.es")
                        .param("contrasena", "una-clave-larga").param("aceptaPrivacidad", "true"))
                .andExpect(status().isForbidden());
        verify(registroService, never()).registrar(any());
    }

    /** Spec cuentas, «Enlace para entrar». */
    @Test
    void laCabeceraOfreceEntrar() throws Exception {
        mvc.perform(get("/registro"))
                .andExpect(content().string(containsString("class=\"barra__entrar\" href=\"/login\">Entrar</a>")));
    }

    /** Spec cuentas, «Credenciales erróneas»: el aviso de la página de inicio de sesión. */
    @Test
    void loginConErrorMuestraElAvisoComun() throws Exception {
        mvc.perform(get("/login").param("error", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Correo o contraseña incorrectos.")));
    }

    /** Spec acceso, «Ruta privada sin sesión». */
    @Test
    void familiaExigeSesion() throws Exception {
        mvc.perform(get("/familia"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
