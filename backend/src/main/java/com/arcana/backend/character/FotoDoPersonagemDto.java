package com.arcana.backend.character;

import com.arcana.backend.character.model.FotoDoPersonagem;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Optional;

public record FotoDoPersonagemDto(String tipo, byte[] conteudo) {

    public static FotoDoPersonagemDto from(FotoDoPersonagem foto) {
        return new FotoDoPersonagemDto(foto.getTipo(), foto.getConteudo());
    }

    public static ResponseEntity<byte[]> comoResposta(Optional<FotoDoPersonagemDto> foto) {
        return foto
                .map(encontrada -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(encontrada.tipo()))
                        .cacheControl(CacheControl.noCache().cachePrivate())
                        .body(encontrada.conteudo()))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
