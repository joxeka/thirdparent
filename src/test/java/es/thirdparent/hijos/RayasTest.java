package es.thirdparent.hijos;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.dto.Rayas;

/** Spec panel-familia, «Cita de varios hijos»: el borde en rayas lleva una raya de cada hijo, por orden. */
class RayasTest {

    private static final HijoVista LUCIA = new HijoVista(5L, "Lucía", "coral");
    private static final HijoVista MARIO = new HijoVista(6L, "Mario", "azul");
    private static final HijoVista ANA = new HijoVista(7L, "Ana", "menta");

    @Test
    void unaRayaDeCadaHijo() {
        assertThat(Rayas.de(List.of(LUCIA, MARIO))).isEqualTo(
                "--rayas: repeating-linear-gradient(-45deg, var(--hijo-coral-f) 0px 22px, var(--hijo-azul-f) 22px 44px)");
        assertThat(Rayas.de(List.of(LUCIA, MARIO, ANA))).endsWith("var(--hijo-menta-f) 44px 66px)");
    }

    @Test
    void deUnSoloHijoODeLaFamiliaSinRayas() {
        assertThat(Rayas.de(List.of(LUCIA))).isNull();
        assertThat(Rayas.de(List.of())).isNull();
    }

    @Test
    void unColorRaroNoSeCuela() {
        assertThat(Rayas.de(List.of(LUCIA, new HijoVista(8L, "Eva", "red);x:(")))).isNull();
    }
}
