package com.arcana.backend.character.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record Carga(
        BigDecimal equipamentosKg,
        BigDecimal itensKg,
        BigDecimal moedasKg,
        int semPeso,
        int forca
) {
    public static final BigDecimal PESO_POR_MOEDA_KG = new BigDecimal("0.01");
    private static final BigDecimal CAPACIDADE_POR_PONTO_DE_FORCA_KG = new BigDecimal("7.5");

    public BigDecimal totalKg() {
        return equipamentosKg.add(itensKg).add(moedasKg).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal capacidadeKg() {
        return CAPACIDADE_POR_PONTO_DE_FORCA_KG.multiply(BigDecimal.valueOf(forca));
    }

    public BigDecimal limiteParaEmpurrarKg() {
        return capacidadeKg().multiply(BigDecimal.valueOf(2));
    }

    public boolean acimaDaCapacidade() {
        return totalKg().compareTo(capacidadeKg()) > 0;
    }

    public NivelDeCarga nivel() {
        if (totalKg().compareTo(limiteParaEmpurrarKg()) > 0) {
            return NivelDeCarga.SOBRECARGA_PESADA;
        }
        return acimaDaCapacidade() ? NivelDeCarga.SOBRECARGA : NivelDeCarga.NORMAL;
    }
}
