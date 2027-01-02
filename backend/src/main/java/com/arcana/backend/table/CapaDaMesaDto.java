package com.arcana.backend.table;

import com.arcana.backend.table.model.CapaDaMesa;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Optional;

public record CapaDaMesaDto(String tipo, byte[] conteudo) {

    public static CapaDaMesaDto from(CapaDaMesa capa) {
        return new CapaDaMesaDto(capa.getTipo(), capa.getConteudo());
    }

    public static ResponseEntity<byte[]> comoResposta(Optional<CapaDaMesaDto> capa) {
        return capa
                .map(encontrada -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(encontrada.tipo()))
                        .cacheControl(CacheControl.noCache().cachePrivate())
                        .body(encontrada.conteudo()))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
