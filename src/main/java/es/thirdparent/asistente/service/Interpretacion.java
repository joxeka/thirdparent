package es.thirdparent.asistente.service;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import es.thirdparent.correo.service.Extraccion.Cosa;

/**
 * Lo que la IA ha entendido de una frase, ya sumado a lo que se llevaba entendido.
 *
 * @param cosas como mucho dos: lo principal y, si es de la agenda, lo que hay que preparar para ello
 * @param paraQuienDicho si se sabe para quién es, aunque sea para toda la familia
 * @param sinPreparar si la familia ha dicho que no hay que preparar nada
 * @param semanal si pide algo que se repite cada semana
 * @param entendida si la frase pide apuntar algo o responde a la pregunta
 */
public record Interpretacion(List<Cosa> cosas, @JsonProperty("para_quien_dicho") boolean paraQuienDicho,
        @JsonProperty("sin_preparar") boolean sinPreparar, boolean semanal, boolean entendida) {

    public Interpretacion {
        cosas = cosas == null ? List.of() : cosas;
    }
}
