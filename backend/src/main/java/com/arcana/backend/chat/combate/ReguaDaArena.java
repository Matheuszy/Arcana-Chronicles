package com.arcana.backend.chat.combate;

public record ReguaDaArena(
        String combateId,
        Long autorId,
        String autor,
        String cor,
        Combate.Posicao origem,
        Combate.Posicao destino
) {}
