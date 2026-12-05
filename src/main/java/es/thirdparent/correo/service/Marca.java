package es.thirdparent.correo.service;

/** Por dónde se iba leyendo una etiqueta: su UIDVALIDITY y el último UID leído. */
public record Marca(long uidValidity, long ultimoUid) {
}
