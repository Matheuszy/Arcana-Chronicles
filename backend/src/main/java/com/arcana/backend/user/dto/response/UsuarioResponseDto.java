package com.arcana.backend.user.dto.response;

import com.arcana.backend.user.model.CodigoAmigo;
import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;

import java.time.LocalDateTime;

public record UsuarioResponseDto(
        Long id,
        String username,
        String email,
        PapelUsuario papel,
        String codigoAmigo,
        LocalDateTime fotoAtualizadaEm
        // senha nunca exposta na resposta
) {
    public static UsuarioResponseDto from(Usuario u) {
        return new UsuarioResponseDto(u.getId(), u.getUsername(), u.getEmail(), u.getPapelAtivo(),
                CodigoAmigo.formatar(u.getCodigoAmigo()), u.getFotoAtualizadaEm());
    }
}
