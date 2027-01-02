package com.arcana.backend.painel;

import java.time.LocalDateTime;

public record UsuarioDoPainelDto(
        Long id,
        String username,
        String papel,
        LocalDateTime criadoEm,
        boolean root,
        long mesasComoMestre,
        long participacoesComoJogador,
        long fichas,
        long chamados,
        boolean suspensa,
        LocalDateTime suspensaAte,
        String suspensaoMotivo
) {}
