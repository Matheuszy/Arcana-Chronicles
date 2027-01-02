package com.arcana.backend.support.controller;

import com.arcana.backend.support.ChamadoResumoDto;
import com.arcana.backend.support.DenunciaDeCapaRequestDto;
import com.arcana.backend.support.service.SuporteService;
import com.arcana.backend.user.model.Usuario;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tables/{mesaId}/capa/denuncia")
public class DenunciaDeCapaController {

    private final SuporteService suporteService;

    public DenunciaDeCapaController(SuporteService suporteService) {
        this.suporteService = suporteService;
    }

    @PostMapping
    public ResponseEntity<ChamadoResumoDto> denunciar(
            @PathVariable Long mesaId,
            @RequestBody(required = false) @Valid DenunciaDeCapaRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        String motivo = pedido == null ? null : pedido.motivo();
        return ResponseEntity.status(HttpStatus.CREATED).body(suporteService.denunciarCapa(mesaId, usuario, motivo));
    }
}
