package com.arcana.backend.table.controller;

import com.arcana.backend.table.CapaDaMesaDto;
import com.arcana.backend.table.service.CapaDaMesaService;
import com.arcana.backend.user.model.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;

@RestController
@RequestMapping("/api/tables/{mesaId}/capa")
public class CapaDaMesaController {

    private final CapaDaMesaService capaDaMesaService;

    public CapaDaMesaController(CapaDaMesaService capaDaMesaService) {
        this.capaDaMesaService = capaDaMesaService;
    }

    @GetMapping
    public ResponseEntity<byte[]> buscar(@PathVariable Long mesaId, @AuthenticationPrincipal Usuario usuario) {
        return CapaDaMesaDto.comoResposta(capaDaMesaService.buscar(mesaId, usuario));
    }

    @PutMapping
    public ResponseEntity<Void> salvar(
            @PathVariable Long mesaId,
            InputStream corpo,
            @AuthenticationPrincipal Usuario usuario) {

        capaDaMesaService.salvar(mesaId, usuario.getId(), corpo);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> remover(
            @PathVariable Long mesaId,
            @AuthenticationPrincipal Usuario usuario) {

        capaDaMesaService.remover(mesaId, usuario.getId());
        return ResponseEntity.noContent().build();
    }
}
