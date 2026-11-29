package com.arcana.backend.character.secao;

import com.arcana.backend.character.PersonagemResponseDto;
import com.arcana.backend.character.model.Personagem;

public record SecaoAparenciaDto(
        PersonagemResponseDto.AparenciaDto aparencia,
        PersonagemResponseDto.CargaDto carga
) {
    public static SecaoAparenciaDto from(Personagem p) {
        return new SecaoAparenciaDto(PersonagemResponseDto.aparencia(p), PersonagemResponseDto.carga(p));
    }
}
