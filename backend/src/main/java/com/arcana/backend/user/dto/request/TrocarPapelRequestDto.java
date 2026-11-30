package com.arcana.backend.user.dto.request;

import com.arcana.backend.user.model.PapelUsuario;
import jakarta.validation.constraints.NotNull;

public record TrocarPapelRequestDto(
        @NotNull(message = "Informe o papel: MESTRE ou JOGADOR")
        PapelUsuario papel
) {}
