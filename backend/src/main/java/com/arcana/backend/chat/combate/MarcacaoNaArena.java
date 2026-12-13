package com.arcana.backend.chat.combate;

import java.util.Set;

public record MarcacaoNaArena(
        MarcadorDaArena marcador,
        Set<Long> jogadores
) {}
