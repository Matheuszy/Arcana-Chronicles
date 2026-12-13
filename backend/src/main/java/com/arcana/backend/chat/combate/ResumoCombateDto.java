package com.arcana.backend.chat.combate;

import java.util.List;

public record ResumoCombateDto(
        String id,
        String nome,
        Combate.Fase fase,
        int rodada,
        List<String> jogadores
) {

    public static ResumoCombateDto de(Combate combate) {
        return de(CombateDto.de(combate));
    }

    public static ResumoCombateDto de(CombateDto combate) {
        return new ResumoCombateDto(combate.id(), combate.nome(), combate.fase(), combate.rodada(),
                combate.participantes().stream()
                        .filter(entrada -> entrada.tipo() == Combate.TipoEntrada.JOGADOR)
                        .map(CombateDto.EntradaDto::nomePersonagem)
                        .toList());
    }
}
