package com.arcana.backend;

import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.painel.MesaDoPainelDto;
import com.arcana.backend.painel.PaginaDto;
import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.TipoDeAlvo;
import com.arcana.backend.painel.repository.ConsultasDoPainel;
import com.arcana.backend.painel.service.AuditoriaDoPainel;
import com.arcana.backend.painel.service.ModeracaoDeMesasService;
import com.arcana.backend.painel.service.PainelService;
import com.arcana.backend.support.model.DecisaoCapa;
import com.arcana.backend.support.service.SuporteService;
import com.arcana.backend.table.EstadoDaCapa;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.service.CapaDaMesaService;
import com.arcana.backend.table.service.MesaService;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.AcessoRoot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ModeracaoDeMesasServiceTest {

    private static final Long MESA_ID = 40L;

    @Mock
    private ConsultasDoPainel consultas;

    @Mock
    private MesaRepository mesaRepository;

    @Mock
    private MesaService mesaService;

    @Mock
    private CapaDaMesaService capaDaMesaService;

    @Mock
    private SuporteService suporteService;

    @Mock
    private GerenciadorMesasAtivas mesasAtivas;

    @Mock
    private AuditoriaDoPainel auditoria;

    private final Usuario root = usuario(1L, "guardiao");
    private final Usuario comum = usuario(2L, "aventureiro");

    private ModeracaoDeMesasService service;

    @BeforeEach
    void setUp() {
        service = new ModeracaoDeMesasService(consultas, mesaRepository, mesaService, capaDaMesaService,
                suporteService, mesasAtivas, new AcessoRoot("guardiao"), auditoria);
    }

    private static Usuario usuario(Long id, String username) {
        Usuario usuario = new Usuario(username, username + "@arcana.test", "hash");
        usuario.setId(id);
        return usuario;
    }

    private static Mesa mesa() {
        Mesa mesa = new Mesa();
        mesa.setId(MESA_ID);
        mesa.setName("Crooked Moon");
        mesa.setMasterName("mestre");
        return mesa;
    }

    @Test
    void deveListarMesasComIndicacaoDeSessaoAoVivo() {
        when(consultas.listarMesas("moon", PainelService.TAMANHO_DA_PAGINA, 0)).thenReturn(List.of(
                new ConsultasDoPainel.LinhaDeMesa(MESA_ID, "Crooked Moon", "mestre", "EM_ANDAMENTO",
                        LocalDateTime.of(2027, 1, 1, 10, 0), 4, true, false)));
        when(consultas.contarMesasPorBusca("moon")).thenReturn(1L);
        when(mesasAtivas.possuiSessaoAtiva(MESA_ID)).thenReturn(true);

        PaginaDto<MesaDoPainelDto> pagina = service.listar(root, " moon ", 0);

        MesaDoPainelDto item = pagina.itens().get(0);
        assertTrue(item.sessaoAtiva());
        assertTrue(item.temCapa());
        assertEquals(4L, item.jogadores());
        assertEquals(1L, pagina.total());
    }

    @Test
    void deveEncerrarAMesaComAvisoDaEquipeERegistrarNaAuditoria() {
        when(mesaService.encerrarPelaModeracao(eq(MESA_ID), anyString())).thenReturn(mesa());

        service.encerrar(root, MESA_ID, "Conteúdo proibido.");

        verify(mesaService).encerrarPelaModeracao(MESA_ID, "A equipe do Arcana encerrou esta mesa.");
        verify(auditoria).registrar(root, AcaoDoPainel.ENCERRAR_MESA, TipoDeAlvo.MESA, MESA_ID,
                "\"Crooked Moon\" de mestre", "Conteúdo proibido.");
    }

    @Test
    void deveExcluirAMesaComAvisoDaEquipeERegistrarNaAuditoria() {
        when(mesaService.excluirPelaModeracao(eq(MESA_ID), anyString())).thenReturn(mesa());

        service.excluir(root, MESA_ID, "Golpe.");

        verify(mesaService).excluirPelaModeracao(MESA_ID, "A equipe do Arcana excluiu esta mesa.");
        verify(auditoria).registrar(root, AcaoDoPainel.EXCLUIR_MESA, TipoDeAlvo.MESA, MESA_ID,
                "\"Crooked Moon\" de mestre", "Golpe.");
    }

    @Test
    void deveRemoverACapaEEncerrarAsDenunciasPendentes() {
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.of(mesa()));
        when(capaDaMesaService.estados(List.of(MESA_ID)))
                .thenReturn(Map.of(MESA_ID, new EstadoDaCapa(LocalDateTime.of(2027, 1, 1, 9, 0), true)));

        service.removerCapa(root, MESA_ID, "Imagem ofensiva.");

        verify(capaDaMesaService).removerAposAnalise(MESA_ID);
        verify(suporteService).encerrarDenunciasPendentesDaCapa(MESA_ID, root, DecisaoCapa.REMOVIDA);
        verify(auditoria).registrar(root, AcaoDoPainel.REMOVER_CAPA, TipoDeAlvo.MESA, MESA_ID,
                "\"Crooked Moon\" de mestre", "Imagem ofensiva.");
    }

    @Test
    void deveAvisarQuandoAMesaNaoTemCapa() {
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.of(mesa()));
        when(capaDaMesaService.estados(List.of(MESA_ID))).thenReturn(Map.of());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.removerCapa(root, MESA_ID, "x"));
        verify(capaDaMesaService, never()).removerAposAnalise(anyLong());
        verifyNoInteractions(auditoria);
    }

    @Test
    void deveEsconderAModeracaoDeMesasDeQuemNaoEhRoot() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.listar(comum, "", 0));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.encerrar(comum, MESA_ID, "x"));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.excluir(comum, MESA_ID, "x"));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.removerCapa(comum, MESA_ID, "x"));
        verifyNoInteractions(consultas, mesaRepository, mesaService, capaDaMesaService, suporteService, auditoria);
        verify(auditoria, never()).registrar(any(), any(), any(), any(), any(), any());
    }
}
