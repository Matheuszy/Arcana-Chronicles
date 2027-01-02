package com.arcana.backend.painel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ExclusaoDeContaRequestDto(

        @NotBlank(message = "Informe o motivo da exclusão.")
        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres.")
        String motivo,

        @NotBlank(message = "Digite o username da conta para confirmar.")
        @Size(max = 100, message = "Digite o username da conta para confirmar.")
        String confirmacao

) {
    public ExclusaoDeContaRequestDto {
        motivo = motivo == null ? null : motivo.trim();
    }
}
