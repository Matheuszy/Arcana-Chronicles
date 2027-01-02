package com.arcana.backend.painel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MotivoRequestDto(

        @NotBlank(message = "Informe o motivo.")
        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres.")
        String motivo

) {
    public MotivoRequestDto {
        motivo = motivo == null ? null : motivo.trim();
    }
}
