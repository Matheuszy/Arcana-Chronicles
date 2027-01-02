package com.arcana.backend.painel.controller;

import com.arcana.backend.painel.MesaDoPainelDto;
import com.arcana.backend.painel.MotivoRequestDto;
import com.arcana.backend.painel.PaginaDto;
import com.arcana.backend.painel.service.ModeracaoDeMesasService;
import com.arcana.backend.user.model.Usuario;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/painel/mesas")
public class ModeracaoDeMesasController {

    private final ModeracaoDeMesasService moderacao;

    public ModeracaoDeMesasController(ModeracaoDeMesasService moderacao) {
        this.moderacao = moderacao;
    }

    @GetMapping
    public ResponseEntity<PaginaDto<MesaDoPainelDto>> listar(
            @RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "0") int pagina,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(moderacao.listar(usuario, busca, pagina));
    }

    @PostMapping("/{mesaId}/encerramento")
    public ResponseEntity<Void> encerrar(
            @PathVariable Long mesaId,
            @RequestBody @Valid MotivoRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        moderacao.encerrar(usuario, mesaId, pedido.motivo());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{mesaId}/exclusao")
    public ResponseEntity<Void> excluir(
            @PathVariable Long mesaId,
            @RequestBody @Valid MotivoRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        moderacao.excluir(usuario, mesaId, pedido.motivo());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{mesaId}/remocao-da-capa")
    public ResponseEntity<Void> removerCapa(
            @PathVariable Long mesaId,
            @RequestBody @Valid MotivoRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        moderacao.removerCapa(usuario, mesaId, pedido.motivo());
        return ResponseEntity.noContent().build();
    }
}
