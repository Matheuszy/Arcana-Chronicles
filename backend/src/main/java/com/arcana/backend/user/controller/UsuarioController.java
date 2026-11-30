package com.arcana.backend.user.controller;

import com.arcana.backend.user.dto.request.AtualizarUsuarioRequestDto;
import com.arcana.backend.user.dto.request.LoginRequestDto;
import com.arcana.backend.user.dto.request.TrocarPapelRequestDto;
import com.arcana.backend.user.dto.request.UnificarContasRequestDto;
import com.arcana.backend.user.dto.request.UsuarioRequestDto;
import com.arcana.backend.user.dto.response.FotoDePerfilDto;
import com.arcana.backend.user.dto.response.LoginResponseDto;
import com.arcana.backend.user.dto.response.ResumoDeExclusaoDto;
import com.arcana.backend.user.dto.response.UnificacaoPendenteDto;
import com.arcana.backend.user.dto.response.UsuarioResponseDto;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.FotoDePerfilService;
import com.arcana.backend.user.service.UnificacaoDeContasService;
import com.arcana.backend.user.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;

@RestController
@RequestMapping("/api/users")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final UnificacaoDeContasService unificacaoDeContasService;
    private final FotoDePerfilService fotoDePerfilService;

    public UsuarioController(UsuarioService usuarioService, UnificacaoDeContasService unificacaoDeContasService,
                             FotoDePerfilService fotoDePerfilService) {
        this.usuarioService = usuarioService;
        this.unificacaoDeContasService = unificacaoDeContasService;
        this.fotoDePerfilService = fotoDePerfilService;
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> buscarFoto(@PathVariable Long id) {
        return FotoDePerfilDto.comoResposta(fotoDePerfilService.buscar(id));
    }

    @PutMapping("/{id}/foto")
    public ResponseEntity<Void> salvarFoto(
            @PathVariable Long id, InputStream corpo, @AuthenticationPrincipal Usuario usuarioAutenticado) {
        fotoDePerfilService.salvar(id, usuarioAutenticado.getId(), corpo);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/foto")
    public ResponseEntity<Void> removerFoto(@PathVariable Long id, @AuthenticationPrincipal Usuario usuarioAutenticado) {
        fotoDePerfilService.remover(id, usuarioAutenticado.getId());
        return ResponseEntity.noContent().build();
    }

    /** POST /api/users/register — cadastro */
    @PostMapping("/register")
    public ResponseEntity<UsuarioResponseDto> register(
            @RequestBody @Valid UsuarioRequestDto dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(usuarioService.criar(dto));
    }

    /** POST /api/users/login — login */
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(
            @RequestBody @Valid LoginRequestDto dto) {

        return ResponseEntity.ok(usuarioService.login(dto));
    }

    @GetMapping("/unificacao")
    public ResponseEntity<UnificacaoPendenteDto> buscarUnificacaoPendente(
            @AuthenticationPrincipal Usuario usuarioAutenticado) {

        return unificacaoDeContasService.buscarPendente(usuarioAutenticado.getId())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/papel-ativo")
    public ResponseEntity<LoginResponseDto> trocarPapelAtivo(
            @RequestBody @Valid TrocarPapelRequestDto dto,
            @AuthenticationPrincipal Usuario usuarioAutenticado) {

        return ResponseEntity.ok(usuarioService.trocarPapelAtivo(usuarioAutenticado.getId(), dto.papel()));
    }

    @PostMapping("/unificacao")
    public ResponseEntity<LoginResponseDto> unificar(
            @RequestBody @Valid UnificarContasRequestDto dto,
            @AuthenticationPrincipal Usuario usuarioAutenticado) {

        return ResponseEntity.ok(unificacaoDeContasService.unificar(usuarioAutenticado.getId(), dto));
    }

    /** GET /api/users/{id} — perfil */
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponseDto> buscarPorId(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuarioAutenticado) {

        return ResponseEntity.ok(usuarioService.buscarPorId(id, usuarioAutenticado.getId()));
    }

    /** PUT /api/users/{id} — atualizar dados */
    @PutMapping("/{id}")
    public ResponseEntity<LoginResponseDto> atualizar(
            @PathVariable Long id,
            @RequestBody @Valid AtualizarUsuarioRequestDto dto,
            @AuthenticationPrincipal Usuario usuarioAutenticado) {

        return ResponseEntity.ok(usuarioService.atualizar(id, dto, usuarioAutenticado.getId()));
    }

    @PostMapping("/{id}/codigo-amigo")
    public ResponseEntity<UsuarioResponseDto> regenerarCodigoAmigo(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuarioAutenticado) {

        return ResponseEntity.ok(usuarioService.regenerarCodigoAmigo(id, usuarioAutenticado.getId()));
    }

    @GetMapping("/{id}/exclusao")
    public ResponseEntity<ResumoDeExclusaoDto> resumoDaExclusao(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuarioAutenticado) {

        return ResponseEntity.ok(usuarioService.resumoDaExclusao(id, usuarioAutenticado.getId()));
    }

    /** DELETE /api/users/{id} */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuarioAutenticado) {

        usuarioService.deletar(id, usuarioAutenticado.getId());
        return ResponseEntity.noContent().build();
    }
}
