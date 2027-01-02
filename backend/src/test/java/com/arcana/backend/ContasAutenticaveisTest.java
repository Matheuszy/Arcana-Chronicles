package com.arcana.backend;

import com.arcana.backend.config.exception.ContaSuspensaException;
import com.arcana.backend.config.security.ContasAutenticaveis;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContasAutenticaveisTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 1, 2, 12, 0);

    @Mock
    private UsuarioRepositorie usuarioRepositorie;

    private ContasAutenticaveis contas;

    @BeforeEach
    void setUp() {
        contas = new ContasAutenticaveis(usuarioRepositorie, Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private Usuario conta() {
        Usuario usuario = new Usuario("aria", "aria@arcana.test", "hash");
        usuario.setId(1L);
        return usuario;
    }

    @Test
    void deveRecusarContaSuspensaDentroDoPrazo() {
        Usuario usuario = conta();
        usuario.suspender("Spam no chat.", AGORA.plusDays(3), AGORA.minusHours(1));
        when(usuarioRepositorie.findById(1L)).thenReturn(Optional.of(usuario));

        assertTrue(contas.buscarAtiva(1L).isEmpty());
        ContaSuspensaException erro = assertThrows(ContaSuspensaException.class, () -> contas.exigirNaoSuspensa(usuario));
        assertTrue(erro.getMessage().contains("até 05/01/2027 às 12:00"));
        assertTrue(erro.getMessage().contains("Spam no chat."));
    }

    @Test
    void deveRecusarContaSuspensaPorTempoIndeterminado() {
        Usuario usuario = conta();
        usuario.suspender("Assédio.", null, AGORA.minusDays(30));

        ContaSuspensaException erro = assertThrows(ContaSuspensaException.class, () -> contas.exigirNaoSuspensa(usuario));
        assertTrue(erro.getMessage().contains("por tempo indeterminado"));
    }

    @Test
    void deveLiberarContaQuandoOPrazoDaSuspensaoAcaba() {
        Usuario usuario = conta();
        usuario.suspender("Spam.", AGORA.minusMinutes(1), AGORA.minusDays(1));
        when(usuarioRepositorie.findById(1L)).thenReturn(Optional.of(usuario));

        assertTrue(contas.buscarAtiva(1L).isPresent());
        assertDoesNotThrow(() -> contas.exigirNaoSuspensa(usuario));
    }

    @Test
    void deveLiberarContaReativada() {
        Usuario usuario = conta();
        usuario.suspender("Spam.", null, AGORA.minusDays(1));
        usuario.reativar();

        assertDoesNotThrow(() -> contas.exigirNaoSuspensa(usuario));
        assertNull(usuario.getSuspensaoMotivo());
    }
}
