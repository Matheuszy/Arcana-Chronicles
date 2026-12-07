package com.arcana.backend.chat.combate;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;

public interface FotosDosTokens {

    FotosDosTokens NENHUMA = personagemIds -> Map.of();

    Map<Long, LocalDateTime> atualizacoes(Collection<Long> personagemIds);
}
