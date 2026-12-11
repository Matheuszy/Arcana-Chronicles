package com.arcana.backend.chat.combate;

import com.arcana.backend.character.FotoDoPersonagemDto;
import com.arcana.backend.character.service.FotoDoPersonagemService;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class FotoDoTokenService {

    private final CombatesVisiveis combatesVisiveis;
    private final FotoDoPersonagemService fotoDoPersonagemService;

    public FotoDoTokenService(CombatesVisiveis combatesVisiveis, FotoDoPersonagemService fotoDoPersonagemService) {
        this.combatesVisiveis = combatesVisiveis;
        this.fotoDoPersonagemService = fotoDoPersonagemService;
    }

    public Optional<FotoDoPersonagemDto> buscar(Long mesaId, String combateId, String entradaId, Long usuarioId) {
        CombatesVisiveis.CombateVisivel visivel = combatesVisiveis.exigirVisivel(mesaId, combateId, usuarioId);
        Combate combate = Combate.restaurar(visivel.combate());
        Combate.Entrada entrada = combate.entradasEmOrdem().stream()
                .filter(candidata -> candidata.getId().equals(entradaId))
                .filter(candidata -> visivel.mestre() || !combate.escondidaDosJogadores(candidata))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Token não encontrado."));
        if (entrada.getPersonagemId() == null) {
            return Optional.empty();
        }
        return fotoDoPersonagemService.buscarDePersonagem(entrada.getPersonagemId());
    }
}
