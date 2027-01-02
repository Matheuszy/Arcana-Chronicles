package com.arcana.backend.painel;

import java.util.Map;

public record NumerosDoPainelDto(
        long totalUsuarios,
        long cadastrosUltimos7Dias,
        Map<String, Long> mesasPorStatus,
        int mesasComSessaoAtiva,
        long chamadosAbertos,
        long chamadosEmAndamento
) {}
