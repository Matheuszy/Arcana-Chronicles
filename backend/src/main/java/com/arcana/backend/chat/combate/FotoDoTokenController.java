package com.arcana.backend.chat.combate;

import com.arcana.backend.character.FotoDoPersonagemDto;
import com.arcana.backend.user.model.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tables/{mesaId}/combates/{combateId}/tokens")
public class FotoDoTokenController {

    private final FotoDoTokenService fotoDoTokenService;

    public FotoDoTokenController(FotoDoTokenService fotoDoTokenService) {
        this.fotoDoTokenService = fotoDoTokenService;
    }

    @GetMapping("/{entradaId}/foto")
    public ResponseEntity<byte[]> buscarFoto(
            @PathVariable Long mesaId,
            @PathVariable String combateId,
            @PathVariable String entradaId,
            @AuthenticationPrincipal Usuario usuario) {

        return FotoDoPersonagemDto.comoResposta(
                fotoDoTokenService.buscar(mesaId, combateId, entradaId, usuario.getId()));
    }
}
