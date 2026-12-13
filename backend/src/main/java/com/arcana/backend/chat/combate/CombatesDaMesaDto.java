package com.arcana.backend.chat.combate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record CombatesDaMesaDto(
        List<CombateDto> completos,
        List<ResumoCombateDto> resumos
) {

    public CombatesDaMesaDto comFotos(Map<Long, LocalDateTime> fotos) {
        if (fotos.isEmpty()) {
            return this;
        }
        return new CombatesDaMesaDto(completos.stream().map(combate -> combate.comFotos(fotos)).toList(), resumos);
    }

    public static CombatesDaMesaDto visaoDo(List<CombateDto> estados, Long userId, boolean ehMestre) {
        List<CombateDto> completos = new ArrayList<>();
        List<ResumoCombateDto> resumos = new ArrayList<>();
        for (CombateDto combate : estados) {
            if (ehMestre) {
                completos.add(combate);
            } else if (combate.temJogador(userId)) {
                completos.add(CombateDto.paraJogador(combate, userId));
            } else {
                resumos.add(ResumoCombateDto.de(combate));
            }
        }
        return new CombatesDaMesaDto(List.copyOf(completos), List.copyOf(resumos));
    }
}
