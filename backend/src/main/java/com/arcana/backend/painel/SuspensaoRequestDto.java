package com.arcana.backend.painel;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SuspensaoRequestDto(

        @NotBlank(message = "Informe o motivo da suspensão.")
        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres.")
        String motivo,

        @Min(value = 1, message = "A suspensão deve durar pelo menos 1 dia.")
        @Max(value = 365, message = "A suspensão com prazo pode durar no máximo 365 dias.")
        Integer dias

) {
    public SuspensaoRequestDto {
        motivo = motivo == null ? null : motivo.trim();
    }
}
