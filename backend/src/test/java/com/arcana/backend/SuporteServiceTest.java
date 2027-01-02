package com.arcana.backend;

import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.TipoDeAlvo;
import com.arcana.backend.painel.service.AuditoriaDoPainel;
import com.arcana.backend.support.ChamadoDetalheDto;
import com.arcana.backend.support.ChamadoResumoDto;
import com.arcana.backend.support.NovoChamadoRequestDto;
import com.arcana.backend.support.model.CategoriaChamado;
import com.arcana.backend.support.model.Chamado;
import com.arcana.backend.support.model.DecisaoCapa;
import com.arcana.backend.support.model.DenunciaDeCapa;
import com.arcana.backend.support.model.MensagemDoChamado;
import com.arcana.backend.support.model.StatusChamado;
import com.arcana.backend.support.repository.ChamadoRepository;
import com.arcana.backend.support.repository.DenunciaDeCapaRepository;
import com.arcana.backend.support.repository.MensagemDoChamadoRepository;
import com.arcana.backend.support.service.SuporteService;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.service.CapaDaMesaService;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import com.arcana.backend.user.service.AcessoRoot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SuporteServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 1, 2, 12, 0);
    private static final Long MESA_ID = 30L;

    @Mock
    private ChamadoRepository chamadoRepository;

    @Mock
    private MensagemDoChamadoRepository mensagemRepository;

    @Mock
    private DenunciaDeCapaRepository denunciaRepository;

    @Mock
    private CapaDaMesaService capaDaMesaService;

    @Mock
    private MesaRepository mesaRepository;

    @Mock
    private UsuarioRepositorie usuarioRepository;

    @Mock
    private AuditoriaDoPainel auditoria;

    private final Usuario autor = usuario(1L, "aria");
    private final Usuario intruso = usuario(2L, "brom");
    private final Usuario root = usuario(3L, "guardiao");

    private SuporteService service;

    @BeforeEach
    void setUp() {
        service = new SuporteService(chamadoRepository, mensagemRepository, denunciaRepository, capaDaMesaService,
                mesaRepository, usuarioRepository, new AcessoRoot("guardiao"), auditoria,
                Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private static Usuario usuario(Long id, String username) {
        Usuario usuario = new Usuario(username, username + "@arcana.test", "hash");
        usuario.setId(id);
        return usuario;
    }

    private static Chamado chamado(Long id, Long autorId, CategoriaChamado categoria, Long mesaId) {
        Chamado chamado = new Chamado(autorId, categoria, "Assunto", mesaId, AGORA.minusDays(1));
        ReflectionTestUtils.setField(chamado, "id", id);
        return chamado;
    }

    private void salvarDevolvendoOMesmo() {
        when(chamadoRepository.save(any(Chamado.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    private void existente(Chamado chamado) {
        when(chamadoRepository.findById(chamado.getId())).thenReturn(Optional.of(chamado));
    }

    private MensagemDoChamado mensagemSalva() {
        ArgumentCaptor<MensagemDoChamado> salva = ArgumentCaptor.forClass(MensagemDoChamado.class);
        verify(mensagemRepository).save(salva.capture());
        return salva.getValue();
    }

    @Test
    void deveAbrirChamadoComAPrimeiraMensagemDoAutor() {
        salvarDevolvendoOMesmo();

        ChamadoDetalheDto detalhe = service.abrir(autor,
                new NovoChamadoRequestDto(CategoriaChamado.BUG, " Dado travou ", " O d20 não rola. "));

        assertEquals("Dado travou", detalhe.chamado().assunto());
        assertEquals(StatusChamado.ABERTO, detalhe.chamado().status());
        MensagemDoChamado mensagem = mensagemSalva();
        assertEquals("O d20 não rola.", mensagem.getTexto());
        assertFalse(mensagem.isDoSuporte());
        assertEquals(autor.getId(), mensagem.getAutorId());
    }

    @Test
    void deveRecusarDenunciaDeCapaPeloFormularioComum() {
        assertThrows(IllegalArgumentException.class, () -> service.abrir(autor,
                new NovoChamadoRequestDto(CategoriaChamado.DENUNCIA_CAPA, "Capa", "Feia")));
        verify(chamadoRepository, never()).save(any());
    }

    @Test
    void deveLimitarACincoChamadosEmAbertoPorUsuario() {
        when(chamadoRepository.countByAutorIdAndStatusNot(autor.getId(), StatusChamado.RESOLVIDO)).thenReturn(5L);

        assertThrows(RegraDeNegocioException.class, () -> service.abrir(autor,
                new NovoChamadoRequestDto(CategoriaChamado.BUG, "Outro", "Mais um")));
        assertThrows(RegraDeNegocioException.class, () -> service.denunciarCapa(MESA_ID, autor, null));
        verify(chamadoRepository, never()).save(any());
    }

    @Test
    void deveMostrarOChamadoSoParaOAutorEParaORoot() {
        Chamado chamado = chamado(10L, autor.getId(), CategoriaChamado.BUG, null);
        existente(chamado);

        assertEquals(10L, service.detalhar(10L, autor).chamado().id());
        assertEquals(10L, service.detalhar(10L, root).chamado().id());
        assertThrows(RecursoNaoEncontradoException.class, () -> service.detalhar(10L, intruso));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.responder(10L, intruso, "oi"));
    }

    @Test
    void deveAssinarAsRespostasDoRootComoEquipeSemRevelarQuemRespondeu() {
        Chamado chamado = chamado(10L, autor.getId(), CategoriaChamado.BUG, null);
        existente(chamado);
        MensagemDoChamado resposta = new MensagemDoChamado(10L, root.getId(), true, "Estamos vendo.", AGORA);
        when(mensagemRepository.findByChamadoIdOrderByCriadaEmAscIdAsc(10L)).thenReturn(List.of(resposta));
        when(usuarioRepository.findAllById(any())).thenReturn(List.of(autor, root));

        ChamadoDetalheDto detalhe = service.detalhar(10L, autor);

        assertEquals("Equipe Arcana", detalhe.mensagens().get(0).autorNome());
        assertTrue(detalhe.mensagens().get(0).doSuporte());
        assertEquals("aria", detalhe.chamado().autorNome());
    }

    @Test
    void devePassarParaEmAndamentoQuandoAEquipeResponde() {
        Chamado chamado = chamado(10L, autor.getId(), CategoriaChamado.BUG, null);
        existente(chamado);
        salvarDevolvendoOMesmo();

        service.responder(10L, root, "Já estamos olhando.");

        assertEquals(StatusChamado.EM_ANDAMENTO, chamado.getStatus());
        assertTrue(mensagemSalva().isDoSuporte());
    }

    @Test
    void deveReabrirOChamadoResolvidoQuandoOAutorVoltaAEscrever() {
        Chamado chamado = chamado(10L, autor.getId(), CategoriaChamado.BUG, null);
        chamado.mudarStatus(StatusChamado.RESOLVIDO, AGORA.minusHours(1));
        existente(chamado);
        salvarDevolvendoOMesmo();

        service.responder(10L, autor, "Voltou a acontecer.");

        assertEquals(StatusChamado.ABERTO, chamado.getStatus());
        assertFalse(mensagemSalva().isDoSuporte());
    }

    @Test
    void deveOcultarACapaEAbrirUmChamadoLigadoAMesaAoDenunciar() {
        Mesa mesa = new Mesa();
        mesa.setId(MESA_ID);
        mesa.setName("Crooked Moon");
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.of(mesa));
        when(capaDaMesaService.ocultarPorDenuncia(MESA_ID, autor.getId())).thenReturn(AGORA.minusDays(2));
        salvarDevolvendoOMesmo();

        ChamadoResumoDto resumo = service.denunciarCapa(MESA_ID, autor, "Conteúdo ofensivo");

        assertEquals(CategoriaChamado.DENUNCIA_CAPA, resumo.categoria());
        assertEquals(MESA_ID, resumo.mesaId());
        assertEquals("Capa da mesa \"Crooked Moon\"", resumo.assunto());
        assertTrue(resumo.aguardandoDecisaoDaCapa());
        verify(denunciaRepository).save(any(DenunciaDeCapa.class));
        assertEquals("Conteúdo ofensivo", mensagemSalva().getTexto());
    }

    @Test
    void deveImpedirQueAMesmaPessoaDenuncieAMesmaCapaDuasVezes() {
        Mesa mesa = new Mesa();
        mesa.setId(MESA_ID);
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.of(mesa));
        when(capaDaMesaService.ocultarPorDenuncia(MESA_ID, autor.getId())).thenReturn(AGORA);
        when(denunciaRepository.existsByMesaIdAndDenuncianteIdAndCapaAtualizadaEm(MESA_ID, autor.getId(), AGORA))
                .thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> service.denunciarCapa(MESA_ID, autor, null));
        verify(chamadoRepository, never()).save(any());
    }

    @Test
    void deveEsconderOPainelDeQuemNaoEhRoot() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.listarNoPainel(intruso, null, null));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.contarAbertos(intruso));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.alterarStatus(10L, intruso, StatusChamado.RESOLVIDO));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.decidirCapa(10L, intruso, DecisaoCapa.REMOVIDA));
        verifyNoInteractions(chamadoRepository, capaDaMesaService, auditoria);
    }

    @Test
    void deveExigirDecisaoSobreACapaAntesDeResolverADenuncia() {
        existente(chamado(10L, autor.getId(), CategoriaChamado.DENUNCIA_CAPA, MESA_ID));

        assertThrows(RegraDeNegocioException.class,
                () -> service.alterarStatus(10L, root, StatusChamado.RESOLVIDO));
        verify(chamadoRepository, never()).save(any());
    }

    @Test
    void deveManterACapaEResolverTodasAsDenunciasPendentesDaMesma() {
        Chamado primeira = chamado(10L, autor.getId(), CategoriaChamado.DENUNCIA_CAPA, MESA_ID);
        Chamado segunda = chamado(11L, intruso.getId(), CategoriaChamado.DENUNCIA_CAPA, MESA_ID);
        existente(primeira);
        when(chamadoRepository.findByMesaIdAndCategoriaAndDecisaoCapaIsNull(MESA_ID, CategoriaChamado.DENUNCIA_CAPA))
                .thenReturn(List.of(primeira, segunda));

        service.decidirCapa(10L, root, DecisaoCapa.MANTIDA);

        verify(capaDaMesaService).liberarAposAnalise(MESA_ID);
        verify(capaDaMesaService, never()).removerAposAnalise(anyLong());
        for (Chamado chamado : List.of(primeira, segunda)) {
            assertEquals(DecisaoCapa.MANTIDA, chamado.getDecisaoCapa());
            assertEquals(StatusChamado.RESOLVIDO, chamado.getStatus());
        }
        verify(mensagemRepository, times(2)).save(any(MensagemDoChamado.class));
        verify(auditoria).registrar(eq(root), eq(AcaoDoPainel.MANTER_CAPA), eq(TipoDeAlvo.MESA), eq(MESA_ID),
                any(), any());
    }

    @Test
    void deveRegistrarNaAuditoriaQuandoORootMudaOStatus() {
        Chamado chamado = chamado(10L, autor.getId(), CategoriaChamado.BUG, null);
        existente(chamado);
        salvarDevolvendoOMesmo();

        service.alterarStatus(10L, root, StatusChamado.RESOLVIDO);

        verify(auditoria).registrar(root, AcaoDoPainel.ALTERAR_STATUS_CHAMADO, TipoDeAlvo.CHAMADO, 10L,
                "Chamado #10 \"Assunto\"", "ABERTO → RESOLVIDO");
    }

    @Test
    void deveRemoverACapaQuandoORootDecideQueElaViolaAsRegras() {
        Chamado denuncia = chamado(10L, autor.getId(), CategoriaChamado.DENUNCIA_CAPA, MESA_ID);
        existente(denuncia);
        when(chamadoRepository.findByMesaIdAndCategoriaAndDecisaoCapaIsNull(MESA_ID, CategoriaChamado.DENUNCIA_CAPA))
                .thenReturn(List.of(denuncia));

        service.decidirCapa(10L, root, DecisaoCapa.REMOVIDA);

        verify(capaDaMesaService).removerAposAnalise(MESA_ID);
        assertEquals(DecisaoCapa.REMOVIDA, denuncia.getDecisaoCapa());
        assertThrows(RegraDeNegocioException.class, () -> service.decidirCapa(10L, root, DecisaoCapa.MANTIDA));
    }
}
