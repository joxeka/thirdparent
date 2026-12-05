package es.thirdparent.correo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import es.thirdparent.correo.config.CorreoAjustes;
import es.thirdparent.correo.model.EstadoConexion;
import es.thirdparent.correo.repository.ConexionCorreoRepository;

/** Lee cada cierto tiempo los buzones activos, de uno en uno. Sin la función configurada, no hace nada. */
@Component
public class LecturaProgramada {

    private static final Logger log = LoggerFactory.getLogger(LecturaProgramada.class);

    private final ConexionCorreoRepository conexiones;
    private final LecturaCorreoService lectura;
    private final CorreoAjustes ajustes;

    public LecturaProgramada(ConexionCorreoRepository conexiones, LecturaCorreoService lectura,
            CorreoAjustes ajustes) {
        this.conexiones = conexiones;
        this.lectura = lectura;
        this.ajustes = ajustes;
    }

    @Scheduled(fixedDelayString = "${thirdparent.correo.intervalo}",
            initialDelayString = "${thirdparent.correo.intervalo}")
    public void leerTodos() {
        if (!ajustes.activo()) {
            return;
        }
        for (var conexion : conexiones.findByEstadoAndEtiquetaIsNotNull(EstadoConexion.ACTIVA)) {
            try {
                lectura.leer(conexion.getFamiliaId());
            } catch (RuntimeException e) {
                log.warn("Ha fallado la lectura programada de la familia {}: {}", conexion.getFamiliaId(),
                        e.getClass().getSimpleName());
            }
        }
    }
}
