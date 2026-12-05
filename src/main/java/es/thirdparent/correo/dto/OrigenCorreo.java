package es.thirdparent.correo.dto;

/** De qué correo viene una cosa: su asunto y el enlace para abrirlo en Gmail. */
public record OrigenCorreo(String asunto, String enlace) {
}
