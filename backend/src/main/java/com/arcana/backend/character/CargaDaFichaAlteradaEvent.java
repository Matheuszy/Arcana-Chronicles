package com.arcana.backend.character;

import com.arcana.backend.character.model.NivelDeCarga;

import java.util.List;

public record CargaDaFichaAlteradaEvent(Long personagemId, String nomePersonagem, NivelDeCarga nivel,
                                        List<Long> mesasDoPersonagem) {}
