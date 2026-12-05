package es.thirdparent.correo.model;

/** Una conexión caída no se vuelve a intentar hasta que la familia conecta de nuevo. */
public enum EstadoConexion {
    ACTIVA,
    CAIDA
}
