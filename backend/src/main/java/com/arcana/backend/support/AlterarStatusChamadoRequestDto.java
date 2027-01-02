package com.arcana.backend.support;

import com.arcana.backend.support.model.StatusChamado;
import jakarta.validation.constraints.NotNull;

public record AlterarStatusChamadoRequestDto(

        @NotNull(message = "Escolha um status.")
        StatusChamado status

) {}
