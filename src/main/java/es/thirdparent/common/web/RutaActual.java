package es.thirdparent.common.web;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Deja la ruta pedida en el modelo para marcar la sección actual en la navegación. */
@ControllerAdvice
public class RutaActual {

    @ModelAttribute("ruta")
    public String ruta(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
