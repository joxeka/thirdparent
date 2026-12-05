package es.thirdparent.correo.service;

import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.stereotype.Component;

import es.thirdparent.correo.config.CorreoAjustes;

/**
 * Cifra las contraseñas de aplicación con AES-GCM ({@link Encryptors#delux}), con la clave de
 * {@code CORREO_CLAVE_CIFRADO} y una sal distinta por conexión.
 */
@Component
public class CifradoContrasenas {

    private final CorreoAjustes ajustes;

    public CifradoContrasenas(CorreoAjustes ajustes) {
        this.ajustes = ajustes;
    }

    /** Sal nueva, en hexadecimal. */
    public String sal() {
        return KeyGenerators.string().generateKey();
    }

    public String cifrar(String contrasena, String sal) {
        return Encryptors.delux(ajustes.claveCifrado(), sal).encrypt(contrasena);
    }

    public String descifrar(String cifrada, String sal) {
        return Encryptors.delux(ajustes.claveCifrado(), sal).decrypt(cifrada);
    }
}
