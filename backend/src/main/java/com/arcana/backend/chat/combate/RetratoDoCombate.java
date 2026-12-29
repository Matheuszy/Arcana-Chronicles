package com.arcana.backend.chat.combate;

import com.arcana.backend.character.model.NivelDeCarga;

import java.time.Instant;
import java.util.BitSet;
import java.util.List;
import java.util.Map;

public record RetratoDoCombate(
        String id,
        String nome,
        Long mestreId,
        Instant criadoEm,
        Combate.Fase fase,
        int rodada,
        int indiceDoTurno,
        int monstrosAdicionados,
        int larguraDaArena,
        int alturaDaArena,
        double metrosPorQuadrado,
        Combate.Fundo fundo,
        Map<Combate.Camada, BitSet> efeitos,
        List<Entrada> entradas
) {

    public record Entrada(
            String id,
            Integer posicaoNaOrdem,
            Combate.TipoEntrada tipo,
            Long controladorId,
            Long personagemId,
            String grupo,
            String nomeJogador,
            String nomePersonagem,
            int modificadorDestreza,
            int bonusIniciativa,
            Iniciativa iniciativa,
            boolean rerolagemLiberada,
            boolean aguardandoFimDoTurno,
            boolean oculto,
            boolean reacaoUsada,
            Combate.Reacao reacaoAberta,
            Combate.Posicao posicao,
            Combate.Tamanho tamanho,
            Combate.Categoria categoria,
            Combate.Vida vida,
            boolean vidaVisivel,
            NivelDeCarga carga,
            String corDaRegua
    ) {}
}
