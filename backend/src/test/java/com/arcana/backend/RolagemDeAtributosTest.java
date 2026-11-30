package com.arcana.backend;

import com.arcana.backend.character.model.RolagemDeAtributos;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RolagemDeAtributosTest {

    private static final List<Integer> QUATRO_SEIS = List.of(6, 6, 6, 6);

    private static List<List<Integer>> seisAtributos(List<Integer> primeiro) {
        return List.of(primeiro, QUATRO_SEIS, QUATRO_SEIS, QUATRO_SEIS, QUATRO_SEIS, QUATRO_SEIS);
    }

    @Test
    void deveSomarOsTresMaioresDadosDescartandoOMenor() {
        assertEquals(15, RolagemDeAtributos.valor(List.of(1, 6, 4, 5)));
        assertEquals(18, RolagemDeAtributos.valor(QUATRO_SEIS));
    }

    @Test
    void deveGarantirOValorMinimoDeOito() {
        assertEquals(8, RolagemDeAtributos.valor(List.of(1, 1, 2, 3)));
        assertEquals(9, RolagemDeAtributos.valor(List.of(1, 2, 3, 4)));
    }

    @Test
    void deveRecusarRolagemComDadosForaDoPadrao() {
        assertThrows(IllegalArgumentException.class, () -> new RolagemDeAtributos(seisAtributos(List.of(6, 6, 6))));
        assertThrows(IllegalArgumentException.class, () -> new RolagemDeAtributos(seisAtributos(List.of(7, 6, 6, 6))));
        assertThrows(IllegalArgumentException.class, () -> new RolagemDeAtributos(seisAtributos(List.of(0, 6, 6, 6))));
        assertThrows(IllegalArgumentException.class,
                () -> new RolagemDeAtributos(seisAtributos(Arrays.asList(null, 6, 6, 6))));
        assertThrows(IllegalArgumentException.class, () -> new RolagemDeAtributos(List.of(QUATRO_SEIS)));
        assertThrows(IllegalArgumentException.class, () -> new RolagemDeAtributos(null));
    }
}
