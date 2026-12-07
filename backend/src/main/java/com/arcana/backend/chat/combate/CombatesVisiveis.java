package com.arcana.backend.chat.combate;

import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.table.service.MesaService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class CombatesVisiveis {

    public record CombateVisivel(RetratoDoCombate combate, boolean mestre) {}

    private final MesaService mesaService;
    private final GerenciadorMesasAtivas mesasAtivas;
    private final ArmazemDeCombates armazem;

    public CombatesVisiveis(MesaService mesaService, GerenciadorMesasAtivas mesasAtivas, ArmazemDeCombates armazem) {
        this.mesaService = mesaService;
        this.mesasAtivas = mesasAtivas;
        this.armazem = armazem;
    }

    public boolean ehMestre(Long mesaId, Long usuarioId) {
        return usuarioId.equals(mesaService.mestreDaMesa(mesaId));
    }

    public CombateVisivel exigirVisivel(Long mesaId, String combateId, Long usuarioId) {
        boolean mestre = ehMestre(mesaId, usuarioId);
        Optional<RetratoDoCombate> encontrado = combate(mesaId, combateId);
        if (!mestre && encontrado.map(combate -> !temJogador(combate, usuarioId)).orElse(true)) {
            throw new AccessDeniedException("Apenas o mestre e os jogadores deste combate podem ver a Arena.");
        }
        return new CombateVisivel(
                encontrado.orElseThrow(() -> new RecursoNaoEncontradoException("Combate não encontrado.")), mestre);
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
