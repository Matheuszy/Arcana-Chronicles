package com.arcana.backend.painel;

import java.time.LocalDateTime;

public record MesaDoPainelDto(
        Long id,
        String nome,
        String mestre,
        String status,
        LocalDateTime criadaEm,
        long jogadores,
        boolean sessaoAtiva,
        boolean temCapa,
        boolean capaOculta
) {}
