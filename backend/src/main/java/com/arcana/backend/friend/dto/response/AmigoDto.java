package com.arcana.backend.friend.dto.response;

import com.arcana.backend.presence.model.EstadoPresenca;

import java.time.LocalDateTime;

public record AmigoDto(
        Long usuarioId,
        String username,
        EstadoPresenca presenca,
        LocalDateTime desde,
        LocalDateTime fotoAtualizadaEm
) {}
