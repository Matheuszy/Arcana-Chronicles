package com.arcana.backend.chat.combate;

import java.util.ArrayList;
import java.util.List;

public record CombatesDaMesaDto(
        List<CombateDto> completos,
        List<ResumoCombateDto> resumos
) {

    public static CombatesDaMesaDto visaoDo(List<CombateDto> estados, Long userId, boolean ehMestre) {
        List<CombateDto> completos = new ArrayList<>();
        List<ResumoCombateDto> resumos = new ArrayList<>();
        for (CombateDto combate : estados) {
            if (ehMestre) {
                completos.add(combate);
            } else if (combate.temJogador(userId)) {
                completos.add(CombateDto.paraJogador(combate));
            } else {
                resumos.add(ResumoCombateDto.de(combate));
            }
        }
        return new CombatesDaMesaDto(List.copyOf(completos), List.copyOf(resumos));
    }
}
