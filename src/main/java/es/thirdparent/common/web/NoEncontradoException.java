package es.thirdparent.common.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * El dato pedido no existe o es de otra familia. Las dos cosas responden igual (404) para no revelar qué datos
 * tienen otras familias.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class NoEncontradoException extends RuntimeException {

    public NoEncontradoException() {
        super("No encontrado");
    }
}
