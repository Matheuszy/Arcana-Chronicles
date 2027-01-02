package com.arcana.backend;

import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.painel.NumerosDoPainelDto;
import com.arcana.backend.painel.PaginaDto;
import com.arcana.backend.painel.UsuarioDoPainelDto;
import com.arcana.backend.painel.repository.ConsultasDoPainel;
import com.arcana.backend.painel.repository.RegistroDeAuditoriaRepository;
import com.arcana.backend.painel.service.PainelService;
import com.arcana.backend.support.model.StatusChamado;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.AcessoRoot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PainelServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 1, 2, 12, 0);

    @Mock
    private ConsultasDoPainel consultas;

    @Mock
    private RegistroDeAuditoriaRepository auditoriaRepository;

    @Mock
    private GerenciadorMesasAtivas mesasAtivas;

    private final Usuario root = usuario(1L, "guardiao");
    private final Usuario comum = usuario(2L, "aventureiro");

    private PainelService service;

    @BeforeEach
    void setUp() {
        service = new PainelService(consultas, auditoriaRepository, mesasAtivas, new AcessoRoot("guardiao"),
                Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private static Usuario usuario(Long id, String username) {
        Usuario usuario = new Usuario(username, username + "@arcana.test", "hash");
        usuario.setId(id);
        return usuario;
    }

    @Test
    void deveEsconderTodoOPainelDeQuemNaoEhRoot() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.numeros(comum));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.usuarios(comum, "", 0));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.auditoria(comum, 0));
        verifyNoInteractions(consultas, auditoriaRepository, mesasAtivas);
    }

    @Test
    void deveContarCadastrosDosUltimosSeteDiasEChamadosPorStatus() {
        when(consultas.contarUsuarios()).thenReturn(42L);
        when(consultas.contarCadastrosDesde(AGORA.minusDays(7))).thenReturn(5L);
        when(consultas.contarMesasPorStatus()).thenReturn(Map.of("ABERTA", 3L));
        when(mesasAtivas.ativas()).thenReturn(List.of());
        when(consultas.contarChamados(StatusChamado.ABERTO)).thenReturn(2L);
        when(consultas.contarChamados(StatusChamado.EM_ANDAMENTO)).thenReturn(1L);

        NumerosDoPainelDto numeros = service.numeros(root);

        assertEquals(42L, numeros.totalUsuarios());
        assertEquals(5L, numeros.cadastrosUltimos7Dias());
        assertEquals(Map.of("ABERTA", 3L), numeros.mesasPorStatus());
        assertEquals(0, numeros.mesasComSessaoAtiva());
        assertEquals(2L, numeros.chamadosAbertos());
        assertEquals(1L, numeros.chamadosEmAndamento());
    }

    @Test
    void devePaginarAListaDeUsuariosEMarcarQuemEhRoot() {
        when(consultas.listarUsuarios("gua", PainelService.TAMANHO_DA_PAGINA, PainelService.TAMANHO_DA_PAGINA))
                .thenReturn(List.of(
                        new ConsultasDoPainel.LinhaDeUsuario(1L, "guardiao", "MESTRE", AGORA, 2, 0, 3, 1,
                                null, null, null),
                        new ConsultasDoPainel.LinhaDeUsuario(7L, "guarda", "JOGADOR", null, 0, 4, 1, 0,
                                AGORA.minusDays(1), AGORA.plusDays(2), "Spam"),
                        new ConsultasDoPainel.LinhaDeUsuario(8L, "guri", "JOGADOR", null, 0, 0, 0, 0,
                                AGORA.minusDays(9), AGORA.minusDays(2), "Prazo vencido")));
        when(consultas.contarUsuariosPorUsername("gua")).thenReturn(22L);

        PaginaDto<UsuarioDoPainelDto> pagina = service.usuarios(root, "  gua ", 1);

        assertEquals(1, pagina.pagina());
        assertEquals(2, pagina.totalPaginas());
        assertEquals(22L, pagina.total());
        assertTrue(pagina.itens().get(0).root());
        assertFalse(pagina.itens().get(1).root());
        assertEquals(4L, pagina.itens().get(1).participacoesComoJogador());
        assertFalse(pagina.itens().get(0).suspensa());
        assertTrue(pagina.itens().get(1).suspensa());
        assertEquals("Spam", pagina.itens().get(1).suspensaoMotivo());
        assertFalse(pagina.itens().get(2).suspensa());
    }

    @Test
    void deveTratarPaginaNegativaComoAPrimeira() {
        when(consultas.listarUsuarios("", PainelService.TAMANHO_DA_PAGINA, 0)).thenReturn(List.of());
        when(consultas.contarUsuariosPorUsername("")).thenReturn(0L);

        PaginaDto<UsuarioDoPainelDto> pagina = service.usuarios(root, null, -3);

        assertEquals(0, pagina.pagina());
        assertEquals(0, pagina.totalPaginas());
    }

    @Test
    void deveRecusarBuscaLongaDemais() {
        assertThrows(IllegalArgumentException.class, () -> service.usuarios(root, "x".repeat(101), 0));
        verifyNoInteractions(consultas);
    }
}
