package com.arcana.backend.user.controller;

import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.AcessoRoot;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/painel")
public class PainelController {

    private final AcessoRoot acessoRoot;

    public PainelController(AcessoRoot acessoRoot) {
        this.acessoRoot = acessoRoot;
    }

    @GetMapping("/acesso")
    public ResponseEntity<Void> verificarAcesso(@AuthenticationPrincipal Usuario usuario) {
        acessoRoot.exigirRoot(usuario);
        return ResponseEntity.noContent().build();
    }
}
