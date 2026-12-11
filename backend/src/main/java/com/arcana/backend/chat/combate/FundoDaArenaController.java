package com.arcana.backend.chat.combate;

import com.arcana.backend.user.model.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;

@RestController
@RequestMapping("/api/tables/{mesaId}/combates/{combateId}/arena/fundo")
public class FundoDaArenaController {

    private final FundoDaArenaService fundoDaArenaService;

    public FundoDaArenaController(FundoDaArenaService fundoDaArenaService) {
        this.fundoDaArenaService = fundoDaArenaService;
    }

    @GetMapping
    public ResponseEntity<byte[]> buscar(
            @PathVariable Long mesaId,
            @PathVariable String combateId,
            @AuthenticationPrincipal Usuario usuario) {

        return ImagemDoFundo.comoResposta(fundoDaArenaService.buscar(mesaId, combateId, usuario.getId()));
    }

    @PutMapping
    public ResponseEntity<Void> salvar(
            @PathVariable Long mesaId,
            @PathVariable String combateId,
            @RequestParam(defaultValue = "false") boolean preparar,
            InputStream corpo,
            @AuthenticationPrincipal Usuario usuario) {

        fundoDaArenaService.salvar(mesaId, combateId, usuario.getId(), corpo, preparar);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> remover(
            @PathVariable Long mesaId,
            @PathVariable String combateId,
            @AuthenticationPrincipal Usuario usuario) {

        fundoDaArenaService.remover(mesaId, combateId, usuario.getId());
        return ResponseEntity.noContent().build();
    }
}
