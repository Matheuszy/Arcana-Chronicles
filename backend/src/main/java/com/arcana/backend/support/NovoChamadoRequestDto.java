package com.arcana.backend.support;

import com.arcana.backend.support.model.CategoriaChamado;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NovoChamadoRequestDto(

        @NotNull(message = "Escolha uma categoria.")
        CategoriaChamado categoria,

        @NotBlank(message = "Escreva um assunto.")
        @Size(max = 120, message = "O assunto deve ter no máximo 120 caracteres.")
        String assunto,

        @NotBlank(message = "Descreva o que aconteceu.")
        @Size(max = 2000, message = "A mensagem deve ter no máximo 2000 caracteres.")
        String mensagem

) {
    public NovoChamadoRequestDto {
        assunto = assunto == null ? null : assunto.trim();
        mensagem = mensagem == null ? null : mensagem.trim();
    }
}
