package es.thirdparent.common.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import es.thirdparent.home.controller.HomeController;

/** Spec acceso: páginas públicas, panel de administración y CSRF. */
@WebMvcTest(HomeController.class)
@Import(SeguridadConfig.class)
class AccesoTest {

    @Autowired
    private MockMvc mvc;

    /** Spec acceso, «Ruta privada sin sesión». */
    @Test
    void rutaPrivadaSinSesionLlevaAlInicioDeSesion() throws Exception {
        mvc.perform(get("/familia"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /** Spec acceso, requisito «Páginas públicas»: los estáticos no piden sesión. */
    @Test
    void estaticosSinSesion() throws Exception {
        mvc.perform(get("/css/publico.css")).andExpect(status().isOk());
    }

    /** Spec acceso, «Usuario sin rol ADMIN». */
    @Test
    void usuarioSinRolAdminNoEntraEnElPanel() throws Exception {
        mvc.perform(get("/admin/").with(user("madre").roles("USER")))
                .andExpect(status().isForbidden());
    }

    /** Spec acceso, «Escritura sin token». */
    @Test
    void escrituraSinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(post("/").with(user("madre").roles("USER")))
                .andExpect(status().isForbidden());
    }
}
