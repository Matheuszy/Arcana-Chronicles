package com.arcana.backend.friend.dto.response;

import com.arcana.backend.friend.model.RelacaoDeAmizade;

public record UsuarioEncontradoDto(
        Long id,
        String username,
        RelacaoDeAmizade relacao,
        Long solicitacaoId
) {}
