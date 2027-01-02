package com.arcana.backend.support;

import java.util.List;

public record ChamadoDetalheDto(
        ChamadoResumoDto chamado,
        List<MensagemDoChamadoDto> mensagens
) {}
