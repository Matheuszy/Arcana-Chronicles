package com.arcana.backend;

import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.config.security.TokenService;
import com.arcana.backend.table.SessoesAtivasDeMesa;
import com.arcana.backend.user.dto.request.UnificarContasRequestDto;
import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.TransferenciaDeConta;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import com.arcana.backend.user.service.UnificacaoDeContasService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UnificacaoDeContasServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 12, 0);

    @Mock
    private UsuarioRepositorie usuarioRepositorie;

    @Mock
    private TransferenciaDeConta transferenciaDeConta;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    @Mock
    private SessoesAtivasDeMesa sessoesAtivas;

    private UnificacaoDeContasService service;

    private final Usuario jogador = conta(1L, "aria", PapelUsuario.JOGADOR, "hash-jogador");
    private final Usuario mestre = conta(2L, "aria_mestre", PapelUsuario.MESTRE, "hash-mestre");

    @BeforeEach
    void setUp() {
        service = new UnificacaoDeContasService(usuarioRepositorie, transferenciaDeConta, passwordEncoder,
                tokenService, sessoesAtivas, Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private static Usuario conta(Long id, String username, PapelUsuario papel, String senha) {
        Usuario usuario = new Usuario(username, "aria@arcana.com", senha, papel);
        usuario.setId(id);
        return usuario;
    }

    private void comPar(Usuario contaAtual, Usuario outraConta) {
        when(usuarioRepositorie.findById(contaAtual.getId())).thenReturn(Optional.of(contaAtual));
        when(usuarioRepositorie.findFirstByEmailIgnoreCaseAndIdNot("aria@arcana.com", contaAtual.getId()))
                .thenReturn(Optional.of(outraConta));
    }

    private void senhaDaOutraContaConfere(String senha, Usuario outraConta) {
        when(passwordEncoder.matches(senha, outraConta.getPassword())).thenReturn(true);
        when(passwordEncoder.encode("nova-senha")).thenReturn("hash-nova");
        when(tokenService.gerarToken(any())).thenReturn("token-unificado");
    }

    @Test
    void deveMostrarAsDuasContasDoParQuandoHaUnificacaoPendente() {
        comPar(jogador, mestre);

        var pendente = service.buscarPendente(1L).orElseThrow();

        assertEquals("aria", pendente.contaAtual().username());
        assertEquals(PapelUsuario.JOGADOR, pendente.contaAtual().papel());
        assertEquals("aria_mestre", pendente.outraConta().username());
        assertEquals(PapelUsuario.MESTRE, pendente.outraConta().papel());
    }

    @Test
    void naoDeveHaverUnificacaoParaContaSemPar() {
        when(usuarioRepositorie.findById(1L)).thenReturn(Optional.of(jogador));

        assertTrue(service.buscarPendente(1L).isEmpty());
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.unificar(1L, new UnificarContasRequestDto("x", "aria", "nova-senha")));
        verifyNoInteractions(transferenciaDeConta);
    }

    @Test
    void deveRecusarSemASenhaCorretaDaOutraConta() {
        comPar(jogador, mestre);
        when(passwordEncoder.matches("errada", "hash-mestre")).thenReturn(false);

        var erro = assertThrows(IllegalArgumentException.class,
                () -> service.unificar(1L, new UnificarContasRequestDto("errada", "aria", "nova-senha")));

        assertEquals("A senha da outra conta não confere.", erro.getMessage());
        verifyNoInteractions(transferenciaDeConta);
    }

    @Test
    void deveRecusarNomeDeUsuarioDeUmaTerceiraConta() {
        comPar(jogador, mestre);
        when(passwordEncoder.matches("senha-mestre", "hash-mestre")).thenReturn(true);
        when(usuarioRepositorie.findByUsernameIgnoreCase("brom"))
                .thenReturn(Optional.of(conta(3L, "brom", PapelUsuario.JOGADOR, "h")));

        assertThrows(RegraDeNegocioException.class,
                () -> service.unificar(1L, new UnificarContasRequestDto("senha-mestre", "brom", "nova-senha")));
        verifyNoInteractions(transferenciaDeConta);
    }

    @Test
    void deveRecusarUnificarEnquantoQualquerDasContasEstaEmUmaMesa() {
        comPar(jogador, mestre);
        when(sessoesAtivas.usuarioEmSessao(1L)).thenReturn(false);
        when(sessoesAtivas.usuarioEmSessao(2L)).thenReturn(true);

        assertThrows(RegraDeNegocioException.class,
                () -> service.unificar(1L, new UnificarContasRequestDto("senha-mestre", "aria", "nova-senha")));
        verifyNoInteractions(transferenciaDeConta, passwordEncoder);
    }

    @Test
    void deveManterAContaDeJogadorEOPapelAtivoDaContaUsadaNoLogin() {
        comPar(mestre, jogador);
        senhaDaOutraContaConfere("senha-jogador", jogador);
        when(usuarioRepositorie.findByUsernameIgnoreCase("aria_mestre")).thenReturn(Optional.of(mestre));

        var resposta = service.unificar(2L, new UnificarContasRequestDto("senha-jogador", "aria_mestre", "nova-senha"));

        verify(transferenciaDeConta).unificar(2L, 1L, "aria_mestre", "hash-nova", PapelUsuario.MESTRE, AGORA);
        ArgumentCaptor<Usuario> contaDoToken = ArgumentCaptor.forClass(Usuario.class);
        verify(tokenService).gerarToken(contaDoToken.capture());
        assertEquals(1L, contaDoToken.getValue().getId());
        assertEquals("aria_mestre", contaDoToken.getValue().getUsername());
        assertEquals(1L, resposta.id());
        assertEquals("aria_mestre", resposta.username());
        assertEquals(PapelUsuario.MESTRE, resposta.papel());
        assertEquals("token-unificado", resposta.token());
        assertFalse(resposta.unificacaoPendente());
    }

    @Test
    void deveAceitarUmNomeNovoDisponivel() {
        comPar(jogador, mestre);
        senhaDaOutraContaConfere("senha-mestre", mestre);
        when(usuarioRepositorie.findByUsernameIgnoreCase("aria_unica")).thenReturn(Optional.empty());

        var resposta = service.unificar(1L, new UnificarContasRequestDto("senha-mestre", "  aria_unica ", "nova-senha"));

        verify(transferenciaDeConta).unificar(2L, 1L, "aria_unica", "hash-nova", PapelUsuario.JOGADOR, AGORA);
        assertEquals("aria_unica", resposta.username());
        assertEquals(PapelUsuario.JOGADOR, resposta.papel());
    }
}
