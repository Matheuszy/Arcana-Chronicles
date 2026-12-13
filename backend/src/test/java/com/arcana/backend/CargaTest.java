package com.arcana.backend;

import com.arcana.backend.character.model.Carga;
import com.arcana.backend.character.model.NivelDeCarga;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CargaTest {

    private static Carga carregando(String kg, int forca) {
        return new Carga(new BigDecimal(kg), BigDecimal.ZERO, BigDecimal.ZERO, 0, forca);
    }

    @Test
    void deveFicarNormalAteACapacidadeDeForcaVezesSeteEMeio() {
        assertEquals(NivelDeCarga.NORMAL, carregando("75", 10).nivel());
    }

    @Test
    void deveFicarComSobrecargaAcimaDaCapacidadeAteOLimiteDeEmpurrar() {
        assertEquals(NivelDeCarga.SOBRECARGA, carregando("75.01", 10).nivel());
        assertEquals(NivelDeCarga.SOBRECARGA, carregando("150", 10).nivel());
    }

    @Test
    void deveFicarComSobrecargaPesadaAcimaDeForcaVezesQuinze() {
        assertEquals(NivelDeCarga.SOBRECARGA_PESADA, carregando("150.01", 10).nivel());
        assertEquals(NivelDeCarga.SOBRECARGA_PESADA, carregando("100", 6).nivel());
    }
}
