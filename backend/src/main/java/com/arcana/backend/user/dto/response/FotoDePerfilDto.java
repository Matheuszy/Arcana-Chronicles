package com.arcana.backend.user.dto.response;

import com.arcana.backend.user.model.FotoDePerfil;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Optional;

public record FotoDePerfilDto(String tipo, byte[] conteudo) {

    public static FotoDePerfilDto from(FotoDePerfil foto) {
        return new FotoDePerfilDto(foto.getTipo(), foto.getConteudo());
    }

    public static ResponseEntity<byte[]> comoResposta(Optional<FotoDePerfilDto> foto) {
        return foto
                .map(encontrada -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(encontrada.tipo()))
                        .cacheControl(CacheControl.noCache().cachePrivate())
                        .body(encontrada.conteudo()))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
