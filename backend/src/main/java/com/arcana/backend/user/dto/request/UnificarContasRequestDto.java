package com.arcana.backend.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UnificarContasRequestDto(

        @NotBlank(message = "Informe a senha da outra conta")
        @Size(max = 72, message = "A senha da outra conta não confere.")
        String senhaDaOutraConta,

        @NotBlank(message = "Username não pode ser vazio")
        @Size(max = 100, message = "Username não pode ter mais de 100 caracteres")
        String username,

        @NotBlank(message = "Senha não pode ser vazia")
        @Size(min = 6, max = 72, message = "Senha deve ter entre 6 e 72 caracteres")
        String novaSenha
) {

    public UnificarContasRequestDto {
        username = FormatoDeConta.normalizarUsername(username);
    }
}
