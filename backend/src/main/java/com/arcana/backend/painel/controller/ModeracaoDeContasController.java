package com.arcana.backend.painel.controller;

import com.arcana.backend.painel.ExclusaoDeContaRequestDto;
import com.arcana.backend.painel.SuspensaoRequestDto;
import com.arcana.backend.painel.service.ModeracaoDeContasService;
import com.arcana.backend.user.model.Usuario;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/painel/usuarios/{usuarioId}")
public class ModeracaoDeContasController {

    private final ModeracaoDeContasService moderacao;

    public ModeracaoDeContasController(ModeracaoDeContasService moderacao) {
        this.moderacao = moderacao;
    }

    @PostMapping("/suspensao")
    public ResponseEntity<Void> suspender(
            @PathVariable Long usuarioId,
            @RequestBody @Valid SuspensaoRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        moderacao.suspender(usuario, usuarioId, pedido.motivo(), pedido.dias());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/suspensao")
    public ResponseEntity<Void> reativar(
            @PathVariable Long usuarioId,
            @AuthenticationPrincipal Usuario usuario) {

        moderacao.reativar(usuario, usuarioId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/exclusao")
    public ResponseEntity<Void> excluir(
            @PathVariable Long usuarioId,
            @RequestBody @Valid ExclusaoDeContaRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        moderacao.excluir(usuario, usuarioId, pedido.motivo(), pedido.confirmacao());
        return ResponseEntity.noContent().build();
    }
}
