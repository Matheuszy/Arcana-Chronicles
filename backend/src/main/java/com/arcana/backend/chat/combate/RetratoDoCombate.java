package com.arcana.backend.chat.combate;

import java.time.Instant;
import java.util.BitSet;
import java.util.List;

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
        BitSet sombra,
        BitSet nevoa,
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
            boolean vidaVisivel
    ) {}
}
