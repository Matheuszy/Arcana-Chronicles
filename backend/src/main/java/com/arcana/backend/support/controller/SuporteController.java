package com.arcana.backend.support.controller;

import com.arcana.backend.support.ChamadoDetalheDto;
import com.arcana.backend.support.ChamadoResumoDto;
import com.arcana.backend.support.NovaMensagemRequestDto;
import com.arcana.backend.support.NovoChamadoRequestDto;
import com.arcana.backend.support.service.SuporteService;
import com.arcana.backend.user.model.Usuario;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/suporte/chamados")
public class SuporteController {

    private final SuporteService suporteService;

    public SuporteController(SuporteService suporteService) {
        this.suporteService = suporteService;
    }

    @PostMapping
    public ResponseEntity<ChamadoDetalheDto> abrir(
            @RequestBody @Valid NovoChamadoRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.status(HttpStatus.CREATED).body(suporteService.abrir(usuario, pedido));
    }

    @GetMapping
    public ResponseEntity<List<ChamadoResumoDto>> meus(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(suporteService.meus(usuario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChamadoDetalheDto> detalhar(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(suporteService.detalhar(id, usuario));
    }

    @PostMapping("/{id}/mensagens")
    public ResponseEntity<ChamadoDetalheDto> responder(
            @PathVariable Long id,
            @RequestBody @Valid NovaMensagemRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(suporteService.responder(id, usuario, pedido.texto()));
    }
}
