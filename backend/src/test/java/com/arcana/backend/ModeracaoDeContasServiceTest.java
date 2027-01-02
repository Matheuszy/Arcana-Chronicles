package com.arcana.backend;

import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.TipoDeAlvo;
import com.arcana.backend.painel.service.AuditoriaDoPainel;
import com.arcana.backend.painel.service.ModeracaoDeContasService;
import com.arcana.backend.user.AcessoDaContaRevogadoEvent;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import com.arcana.backend.user.service.AcessoRoot;
import com.arcana.backend.user.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ModeracaoDeContasServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 1, 2, 12, 0);

    @Mock
    private UsuarioRepositorie usuarioRepositorie;

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private AuditoriaDoPainel auditoria;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private final Usuario root = usuario(1L, "guardiao");
    private final Usuario outroRoot = usuario(2L, "vigia");
    private final Usuario alvo = usuario(3L, "baderneiro");

    private ModeracaoDeContasService service;

    @BeforeEach
    void setUp() {
        service = new ModeracaoDeContasService(usuarioRepositorie, usuarioService, new AcessoRoot("guardiao,vigia"),
                auditoria, eventPublisher, Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private static Usuario usuario(Long id, String username) {
        Usuario usuario = new Usuario(username, username + "@arcana.test", "hash");
        usuario.setId(id);
        return usuario;
    }

    private void existente(Usuario usuario) {
        when(usuarioRepositorie.findById(usuario.getId())).thenReturn(Optional.of(usuario));
    }

    @Test
    void deveSuspenderComPrazoDerrubarAsConexoesERegistrarNaAuditoria() {
        existente(alvo);

        service.suspender(root, 3L, "Spam no chat.", 7);

        assertEquals(AGORA, alvo.getSuspensaEm());
        assertEquals(AGORA.plusDays(7), alvo.getSuspensaAte());
        assertEquals("Spam no chat.", alvo.getSuspensaoMotivo());
        verify(usuarioRepositorie).save(alvo);
        verify(eventPublisher).publishEvent(any(AcessoDaContaRevogadoEvent.class));
        verify(auditoria).registrar(root, AcaoDoPainel.SUSPENDER_CONTA, TipoDeAlvo.USUARIO, 3L, "baderneiro",
                "Spam no chat. (por 7 dias)");
    }

    @Test
    void deveSuspenderPorTempoIndeterminadoQuandoNaoHaPrazo() {
        existente(alvo);

        service.suspender(root, 3L, "Assédio.", null);

        assertNull(alvo.getSuspensaAte());
        assertTrue(alvo.estaSuspensa(AGORA.plusYears(5)));
    }

    @Test
    void deveImpedirQueORootSuspendaOuExcluaASiMesmoOuOutroRoot() {
        existente(root);
        existente(outroRoot);

        assertThrows(IllegalArgumentException.class, () -> service.suspender(root, 1L, "x", null));
        assertThrows(RegraDeNegocioException.class, () -> service.suspender(root, 2L, "x", null));
        assertThrows(IllegalArgumentException.class, () -> service.excluir(root, 1L, "x", "guardiao"));
        assertThrows(RegraDeNegocioException.class, () -> service.excluir(root, 2L, "x", "vigia"));
        verify(usuarioRepositorie, never()).save(any());
        verify(usuarioService, never()).excluirConta(anyLong());
        verifyNoInteractions(auditoria, eventPublisher);
    }

    @Test
    void deveReativarContaSuspensa() {
        alvo.suspender("Spam.", null, AGORA.minusDays(1));
        existente(alvo);

        service.reativar(root, 3L);

        assertNull(alvo.getSuspensaEm());
        verify(auditoria).registrar(root, AcaoDoPainel.REATIVAR_CONTA, TipoDeAlvo.USUARIO, 3L, "baderneiro", null);
    }

    @Test
    void deveAvisarQuandoAContaNaoEstaSuspensa() {
        existente(alvo);

        assertThrows(RegraDeNegocioException.class, () -> service.reativar(root, 3L));
    }

    @Test
    void deveExigirOUsernameExatoParaExcluir() {
        existente(alvo);

        assertThrows(IllegalArgumentException.class, () -> service.excluir(root, 3L, "Fraude.", "Baderneiro"));
        verify(usuarioService, never()).excluirConta(anyLong());
    }

    @Test
    void deveExcluirAContaDerrubandoAsConexoesERegistrandoNaAuditoria() {
        existente(alvo);

        service.excluir(root, 3L, "Fraude.", " baderneiro ");

        verify(eventPublisher).publishEvent(any(AcessoDaContaRevogadoEvent.class));
        verify(usuarioService).excluirConta(3L);
        verify(auditoria).registrar(root, AcaoDoPainel.EXCLUIR_CONTA, TipoDeAlvo.USUARIO, 3L, "baderneiro", "Fraude.");
    }

    @Test
    void deveEsconderAModeracaoDeQuemNaoEhRoot() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.suspender(alvo, 1L, "x", null));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.reativar(alvo, 1L));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.excluir(alvo, 1L, "x", "guardiao"));
        verifyNoInteractions(usuarioRepositorie, usuarioService, auditoria, eventPublisher);
    }
}
