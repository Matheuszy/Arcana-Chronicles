package com.arcana.backend.support;

import jakarta.validation.constraints.Size;

public record DenunciaDeCapaRequestDto(

        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres.")
        String motivo

) {
    public DenunciaDeCapaRequestDto {
        motivo = motivo == null ? null : motivo.trim();
    }
}
