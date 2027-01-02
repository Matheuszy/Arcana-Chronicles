package com.arcana.backend.support;

import java.time.LocalDateTime;

public record MensagemDoChamadoDto(
        Long id,
        String autorNome,
        boolean doSuporte,
        boolean minha,
        String texto,
        LocalDateTime criadaEm
) {}
