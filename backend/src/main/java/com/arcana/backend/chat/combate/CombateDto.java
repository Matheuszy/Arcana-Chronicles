package com.arcana.backend.chat.combate;

import java.util.List;

public record CombateDto(
        String id,
        String nome,
        Combate.Fase fase,
        int rodada,
        String turnoDe,
        Long controladorDoTurno,
        boolean turnoOculto,
        ArenaDto arena,
        List<EntradaDto> participantes
) {

    public record ArenaDto(int largura, int altura, double metrosPorQuadrado) {}

    public record EntradaDto(
            String id,
            Combate.TipoEntrada tipo,
            Long controladorId,
            Long personagemId,
            String grupo,
            String nomeJogador,
            String nomePersonagem,
            boolean aguardandoRolagem,
            boolean rerolagemLiberada,
            boolean aguardandoFimDoTurno,
            boolean oculto,
            boolean reacaoUsada,
            Combate.Reacao reacaoAberta,
            Iniciativa iniciativa,
            Integer x,
            Integer y,
            Combate.Tamanho tamanho,
            Combate.Categoria categoria
    ) {

        static EntradaDto de(Combate.Entrada entrada) {
            return new EntradaDto(entrada.getId(), entrada.getTipo(), entrada.getControladorId(),
                    entrada.getPersonagemId(), entrada.getGrupo(), entrada.getNomeJogador(),
                    entrada.getNomePersonagem(), entrada.aguardandoRolagem(), entrada.isRerolagemLiberada(),
                    entrada.isAguardandoFimDoTurno(), entrada.isOculto(), entrada.isReacaoUsada(),
                    entrada.getReacaoAberta(), entrada.getIniciativa(),
                    entrada.getPosicao() == null ? null : entrada.getPosicao().x(),
                    entrada.getPosicao() == null ? null : entrada.getPosicao().y(),
                    entrada.getTamanho(), entrada.getCategoria());
        }
    }

    public static CombateDto de(Combate combate) {
        return new CombateDto(
                combate.getId(),
                combate.getNome(),
                combate.getFase(),
                combate.getRodada(),
                combate.idDoTurno(),
                combate.controladorDoTurno(),
                combate.turnoOculto(),
                new ArenaDto(combate.getLarguraDaArena(), combate.getAlturaDaArena(), combate.getMetrosPorQuadrado()),
                combate.entradasEmOrdem().stream().map(EntradaDto::de).toList());
    }

    public static CombateDto paraJogador(Combate combate) {
        return paraJogador(de(combate));
    }

    public static CombateDto paraJogador(CombateDto completo) {
        return new CombateDto(
                completo.id(),
                completo.nome(),
                completo.fase(),
                completo.rodada(),
                completo.turnoOculto() ? null : completo.turnoDe(),
                completo.controladorDoTurno(),
                completo.turnoOculto(),
                completo.arena(),
                completo.participantes().stream()
                        .filter(entrada -> !entrada.oculto())
                        .toList());
    }

    public boolean temJogador(Long jogadorId) {
        String entradaId = Combate.idDoJogador(jogadorId);
        return participantes.stream()
                .anyMatch(entrada -> entrada.tipo() == Combate.TipoEntrada.JOGADOR && entrada.id().equals(entradaId));
    }
}
