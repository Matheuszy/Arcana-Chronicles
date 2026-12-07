package com.arcana.backend.chat.combate;

import com.arcana.backend.character.FotoDoPersonagemDto;
import com.arcana.backend.character.service.FotoDoPersonagemService;
import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.table.service.MesaService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class FotoDoTokenService {

    private final MesaService mesaService;
    private final GerenciadorMesasAtivas mesasAtivas;
    private final ArmazemDeCombates armazem;
    private final FotoDoPersonagemService fotoDoPersonagemService;

    public FotoDoTokenService(MesaService mesaService, GerenciadorMesasAtivas mesasAtivas, ArmazemDeCombates armazem,
                              FotoDoPersonagemService fotoDoPersonagemService) {
        this.mesaService = mesaService;
        this.mesasAtivas = mesasAtivas;
        this.armazem = armazem;
        this.fotoDoPersonagemService = fotoDoPersonagemService;
    }

    public Optional<FotoDoPersonagemDto> buscar(Long mesaId, String combateId, String entradaId, Long usuarioId) {
        boolean mestre = usuarioId.equals(mesaService.mestreDaMesa(mesaId));
        Optional<RetratoDoCombate> encontrado = combate(mesaId, combateId);
        if (!mestre && encontrado.map(combate -> !temJogador(combate, usuarioId)).orElse(true)) {
            throw new AccessDeniedException("Apenas o mestre e os jogadores deste combate podem ver os tokens.");
        }
        RetratoDoCombate.Entrada entrada = encontrado
                .flatMap(combate -> combate.entradas().stream()
                        .filter(candidata -> candidata.id().equals(entradaId))
                        .filter(candidata -> mestre || !candidata.oculto())
                        .findFirst())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Token não encontrado."));
        if (entrada.personagemId() == null) {
            return Optional.empty();
        }
        return fotoDoPersonagemService.buscarDePersonagem(entrada.personagemId());
    }

    private Optional<RetratoDoCombate> combate(Long mesaId, String combateId) {
        return mesasAtivas.buscar(mesaId)
                .map(mesa -> mesa.combate().retratoDe(combateId))
                .orElseGet(() -> armazem.daMesa(mesaId).stream()
                        .filter(combate -> combate.id().equals(combateId))
                        .findFirst());
    }

    private static boolean temJogador(RetratoDoCombate combate, Long usuarioId) {
        return combate.entradas().stream()
                .anyMatch(entrada -> entrada.tipo() == Combate.TipoEntrada.JOGADOR
                        && usuarioId.equals(entrada.controladorId()));
    }
}
