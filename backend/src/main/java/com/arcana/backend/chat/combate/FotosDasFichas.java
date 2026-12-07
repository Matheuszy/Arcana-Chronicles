package com.arcana.backend.chat.combate;

import com.arcana.backend.character.service.FotoDoPersonagemService;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;

@Component
public class FotosDasFichas implements FotosDosTokens {

    private final FotoDoPersonagemService fotoDoPersonagemService;

    public FotosDasFichas(FotoDoPersonagemService fotoDoPersonagemService) {
        this.fotoDoPersonagemService = fotoDoPersonagemService;
    }

    @Override
    public Map<Long, LocalDateTime> atualizacoes(Collection<Long> personagemIds) {
        return fotoDoPersonagemService.atualizacoes(personagemIds);
    }
}
