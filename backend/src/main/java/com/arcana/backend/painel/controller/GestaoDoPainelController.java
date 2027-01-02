package com.arcana.backend.painel.controller;

import com.arcana.backend.painel.NumerosDoPainelDto;
import com.arcana.backend.painel.PaginaDto;
import com.arcana.backend.painel.RegistroDeAuditoriaDto;
import com.arcana.backend.painel.UsuarioDoPainelDto;
import com.arcana.backend.painel.service.PainelService;
import com.arcana.backend.user.model.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/painel")
public class GestaoDoPainelController {

    private final PainelService painelService;

    public GestaoDoPainelController(PainelService painelService) {
        this.painelService = painelService;
    }

    @GetMapping("/numeros")
    public ResponseEntity<NumerosDoPainelDto> numeros(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(painelService.numeros(usuario));
    }

    @GetMapping("/usuarios")
    public ResponseEntity<PaginaDto<UsuarioDoPainelDto>> usuarios(
            @RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "0") int pagina,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(painelService.usuarios(usuario, busca, pagina));
    }

    @GetMapping("/auditoria")
    public ResponseEntity<PaginaDto<RegistroDeAuditoriaDto>> auditoria(
            @RequestParam(defaultValue = "0") int pagina,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(painelService.auditoria(usuario, pagina));
    }
}
