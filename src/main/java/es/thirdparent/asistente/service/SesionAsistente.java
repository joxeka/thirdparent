package es.thirdparent.asistente.service;

import java.io.Serializable;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import es.thirdparent.asistente.model.Borrador;

/** El borrador del asistente en la sesión HTTP; se pierde al cerrar la sesión. */
@Component
@SessionScope
public class SesionAsistente implements Serializable {

    private Borrador borrador;

    /** El borrador de esa familia; uno nuevo si no hay o es de otra. */
    public Borrador de(Long familiaId) {
        if (borrador == null || !borrador.getFamiliaId().equals(familiaId)) {
            borrador = new Borrador(familiaId);
        }
        return borrador;
    }

    /** El borrador de esa familia, si hay uno. */
    public Borrador actual(Long familiaId) {
        return borrador != null && borrador.getFamiliaId().equals(familiaId) ? borrador : null;
    }

    public void olvidar() {
        borrador = null;
    }
}
