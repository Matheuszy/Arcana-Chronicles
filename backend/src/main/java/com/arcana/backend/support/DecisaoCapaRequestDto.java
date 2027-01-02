package com.arcana.backend.support;

import com.arcana.backend.support.model.DecisaoCapa;
import jakarta.validation.constraints.NotNull;

public record DecisaoCapaRequestDto(

        @NotNull(message = "Escolha se a capa fica ou sai.")
        DecisaoCapa decisao

) {}
