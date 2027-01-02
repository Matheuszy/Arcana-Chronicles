package com.arcana.backend.support;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NovaMensagemRequestDto(

        @NotBlank(message = "Escreva uma mensagem.")
        @Size(max = 2000, message = "A mensagem deve ter no máximo 2000 caracteres.")
        String texto

) {
    public NovaMensagemRequestDto {
        texto = texto == null ? null : texto.trim();
    }
}
