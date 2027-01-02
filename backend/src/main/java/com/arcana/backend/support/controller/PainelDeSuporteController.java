package com.arcana.backend.support.controller;

import com.arcana.backend.support.AlterarStatusChamadoRequestDto;
import com.arcana.backend.support.ChamadoDetalheDto;
import com.arcana.backend.support.ChamadoResumoDto;
import com.arcana.backend.support.ContagemDeChamadosDto;
import com.arcana.backend.support.DecisaoCapaRequestDto;
import com.arcana.backend.support.model.CategoriaChamado;
import com.arcana.backend.support.model.StatusChamado;
import com.arcana.backend.support.service.SuporteService;
import com.arcana.backend.user.model.Usuario;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/painel/chamados")
public class PainelDeSuporteController {

    private final SuporteService suporteService;

    public PainelDeSuporteController(SuporteService suporteService) {
        this.suporteService = suporteService;
    }

    @GetMapping
    public ResponseEntity<List<ChamadoResumoDto>> listar(
            @RequestParam(required = false) StatusChamado status,
            @RequestParam(required = false) CategoriaChamado categoria,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(suporteService.listarNoPainel(usuario, status, categoria));
    }

    @GetMapping("/contagem")
    public ResponseEntity<ContagemDeChamadosDto> contar(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(suporteService.contarAbertos(usuario));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ChamadoDetalheDto> alterarStatus(
            @PathVariable Long id,
            @RequestBody @Valid AlterarStatusChamadoRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(suporteService.alterarStatus(id, usuario, pedido.status()));
    }

    @PostMapping("/{id}/decisao-da-capa")
    public ResponseEntity<ChamadoDetalheDto> decidirCapa(
            @PathVariable Long id,
            @RequestBody @Valid DecisaoCapaRequestDto pedido,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(suporteService.decidirCapa(id, usuario, pedido.decisao()));
    }
}
