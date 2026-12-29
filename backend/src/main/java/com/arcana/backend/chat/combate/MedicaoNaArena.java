package com.arcana.backend.chat.combate;

import java.util.Set;

public record MedicaoNaArena(
        ReguaDaArena regua,
        Set<Long> jogadores
) {}
