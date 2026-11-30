package com.arcana.backend.character.secao;

import com.arcana.backend.character.PersonagemRequestDto;
import jakarta.validation.Valid;

public record SecaoAparenciaRequestDto(
        @Valid
        PersonagemRequestDto.AparenciaDto aparencia
) {
    public static SecaoAparenciaRequestDto de(PersonagemRequestDto dto) {
        return new SecaoAparenciaRequestDto(dto.aparencia());
    }
}
