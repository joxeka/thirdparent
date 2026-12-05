package es.thirdparent.correo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import es.thirdparent.correo.dto.ReglaForm;
import es.thirdparent.correo.model.CorreoLeido;
import es.thirdparent.correo.model.ReglaRemitente;
import es.thirdparent.correo.repository.CorreoLeidoRepository;
import es.thirdparent.correo.repository.ReglaRemitenteRepository;
import es.thirdparent.correo.service.ReglasRemitenteService;
import es.thirdparent.hijos.dto.HijoVista;
import es.thirdparent.hijos.service.HijosService;

/** Spec correo-del-cole, «Correos de la profesora de Mario» y «Borrar una regla»: qué guarda y cuándo se aplica. */
class ReglasRemitenteServiceTest {

    private static final Long FAMILIA = 1L;

    private final ReglaRemitenteRepository repo = mock(ReglaRemitenteRepository.class);
    private final CorreoLeidoRepository correos = mock(CorreoLeidoRepository.class);
    private final HijosService hijos = mock(HijosService.class);
    private final ReglasRemitenteService reglas = new ReglasRemitenteService(repo, correos, hijos,
            Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneOffset.UTC));

    private void correoDe(String remitente) {
        CorreoLeido c = new CorreoLeido(FAMILIA, "<a@cole.es>", "Religión", Instant.now(), null);
        c.anotarRemitente(remitente);
        when(correos.findByIdAndFamiliaId(9L, FAMILIA)).thenReturn(Optional.of(c));
    }

    @Test
    void guardaSoloHijosDeLaFamiliaYSustituyeLaAnterior() {
        correoDe("profe.mario@cole.es");
        when(hijos.vistas(FAMILIA)).thenReturn(List.of(new HijoVista(6L, "Mario", "azul")));
        ReglaRemitente anterior = new ReglaRemitente(FAMILIA, "profe.mario@cole.es", Instant.now());
        anterior.cambiar(true, Set.of());
        when(repo.findByFamiliaIdAndRemitente(FAMILIA, "profe.mario@cole.es")).thenReturn(Optional.of(anterior));
        ReglaForm form = new ReglaForm();
        form.setHijos(List.of(6L, 99L));

        assertThat(reglas.guardar(FAMILIA, 9L, form)).isTrue();

        ArgumentCaptor<ReglaRemitente> guardada = ArgumentCaptor.forClass(ReglaRemitente.class);
        verify(repo).save(guardada.capture());
        assertThat(guardada.getValue()).isSameAs(anterior);
        assertThat(guardada.getValue().isParaTodos()).isFalse();
        assertThat(guardada.getValue().getHijos()).containsExactly(6L);
    }

    @Test
    void sinNadieDeLaFamiliaNoSeGuarda() {
        correoDe("profe.mario@cole.es");
        when(hijos.vistas(FAMILIA)).thenReturn(List.of(new HijoVista(6L, "Mario", "azul")));
        ReglaForm form = new ReglaForm();
        form.setHijos(List.of(99L));

        assertThat(reglas.guardar(FAMILIA, 9L, form)).isFalse();
        verify(repo, never()).save(any());
    }

    @Test
    void unaReglaSinHijosNoSeAplica() {
        ReglaRemitente huerfana = new ReglaRemitente(FAMILIA, "profe@cole.es", Instant.now());
        when(repo.findByFamiliaIdAndRemitente(FAMILIA, "profe@cole.es")).thenReturn(Optional.of(huerfana));
        ReglaRemitente deTodos = new ReglaRemitente(FAMILIA, "direccion@cole.es", Instant.now());
        deTodos.cambiar(true, Set.of(6L));
        when(repo.findByFamiliaIdAndRemitente(FAMILIA, "direccion@cole.es")).thenReturn(Optional.of(deTodos));

        assertThat(reglas.para(FAMILIA, "profe@cole.es")).isEmpty();
        assertThat(reglas.para(FAMILIA, "direccion@cole.es")).contains(Set.of());
        assertThat(reglas.para(FAMILIA, null)).isEmpty();
    }
}
