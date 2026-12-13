package com.arcana.backend.chat.combate;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Optional;

public record ImagemDoFundo(String tipo, byte[] conteudo) {

    public static ResponseEntity<byte[]> comoResposta(Optional<ImagemDoFundo> imagem) {
        return imagem
                .map(encontrada -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(encontrada.tipo()))
                        .cacheControl(CacheControl.noCache().cachePrivate())
                        .body(encontrada.conteudo()))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
