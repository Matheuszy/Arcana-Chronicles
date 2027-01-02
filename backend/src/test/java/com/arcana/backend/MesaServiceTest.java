package com.arcana.backend;

import com.arcana.backend.presence.NotificacaoDeUsuarioEvent;
import com.arcana.backend.presence.model.TipoMensagemDoCanal;
import com.arcana.backend.character.FotoDoPersonagemDto;
import com.arcana.backend.character.model.Atributo;
import com.arcana.backend.character.model.Atributos;
import com.arcana.backend.character.model.Pericia;
import com.arcana.backend.character.model.Personagem;
import com.arcana.backend.character.model.TipoJogador;
import com.arcana.backend.character.model.RolagemDeFicha;
import com.arcana.backend.character.model.TipoRolagemFicha;
import com.arcana.backend.character.repository.PersonagemRepository;
import com.arcana.backend.character.repository.RolagemDeFichaRepository;
import com.arcana.backend.character.service.FotoDoPersonagemService;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.table.MesaRequestDto;
import com.arcana.backend.table.MesaStatusAlteradoEvent;
import com.arcana.backend.table.SessaoEncerradaPelaModeracaoEvent;
import com.arcana.backend.table.ParticipanteRemovidoEvent;
import com.arcana.backend.table.ParticipantesAlteradosEvent;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.model.Participante;
import com.arcana.backend.table.model.SolicitacaoEntrada;
import com.arcana.backend.table.model.StatusMesa;
import com.arcana.backend.table.model.StatusSolicitacao;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.repository.SolicitacaoEntradaRepository;
import com.arcana.backend.table.service.CapaDaMesaService;
import com.arcana.backend.table.service.MesaService;
import com.arcana.backend.table.MesaResponseDto;
import com.arcana.backend.user.FotoDePerfilAlteradaEvent;
import com.arcana.backend.user.UsuarioRenomeadoEvent;
import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.FotoDePerfilService;
import com.arcana.backend.user.service.RegrasDePapel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MesaServiceTest {

    @Mock
    private MesaRepository mesaRepository;

    @Mock
    private PersonagemRepository personagemRepository;

    @Mock
    private SolicitacaoEntradaRepository solicitacaoRepository;

    @Mock
    private RolagemDeFichaRepository rolagemDeFichaRepository;

    @Mock
    private FotoDoPersonagemService fotoDoPersonagemService;

    @Mock
    private FotoDePerfilService fotoDePerfilService;

    @Mock
    private CapaDaMesaService capaDaMesaService;

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 10, 29, 15, 0);

    private final List<Object> eventosPublicados = new ArrayList<>();
    private final Set<Long> mesasComSessaoAtiva = new HashSet<>();
    private MesaService service;

    @BeforeEach
    void setUp() {
        Clock relogio = Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new MesaService(mesaRepository, personagemRepository, solicitacaoRepository, relogio,
                eventosPublicados::add, mesasComSessaoAtiva::contains, rolagemDeFichaRepository,
                fotoDoPersonagemService, new RegrasDePapel(), fotoDePerfilService, capaDaMesaService);
    }

    private SolicitacaoEntrada solicitacaoRecusadaHa(Duration tempoDesdeARecusa) {
        SolicitacaoEntrada solicitacao = new SolicitacaoEntrada(1L, 2L, "joao", 100L);
        solicitacao.setStatus(StatusSolicitacao.RECUSADA);
        solicitacao.setDecidedAt(AGORA.minus(tempoDesdeARecusa));
        return solicitacao;
    }

    @Test
    void devePermitirChatParaParticipanteDaMesa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        var acesso = service.validarAcessoAoChat(1L, conta(2L, "joao", PapelUsuario.JOGADOR));

        assertEquals(2L, acesso.userId());
        assertEquals("joao", acesso.displayName());
        assertEquals("JOGADOR", acesso.role());
    }

    @Test
    void deveNegarChatParaJogadorDaMesaQueEstaNoPapelMestre() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.validarAcessoAoChat(1L, conta(2L, "joao", PapelUsuario.MESTRE)));
        assertEquals("Você participa desta mesa como jogador. Troque para o papel Jogador para entrar.", erro.getMessage());
    }

    @Test
    void deveNegarChatParaMestreDaMesaQueEstaNoPapelJogador() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.validarAcessoAoChat(1L, conta(1L, "gandalf", PapelUsuario.JOGADOR)));
        assertEquals("Você é o mestre desta mesa. Troque para o papel Mestre para entrar.", erro.getMessage());
    }

    @Test
    void devePermitirChatParaOMestreDaMesaNoPapelMestre() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertEquals("MESTRE", service.validarAcessoAoChat(1L, conta(1L, "gandalf", PapelUsuario.MESTRE)).role());
    }

    @Test
    void deveNegarChatParaQuemNaoParticipaDaMesa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        assertThrows(AccessDeniedException.class, () -> service.validarAcessoAoChat(1L, conta(2L, "joao", PapelUsuario.JOGADOR)));
    }

    @Test
    void deveNegarChatDeMesaEncerradaMesmoParaParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setStatus(StatusMesa.ENCERRADA);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class, () -> service.validarAcessoAoChat(1L, conta(1L, "gandalf", PapelUsuario.MESTRE)));
    }

    @Test
    void deveNegarNovaSolicitacaoAntesDe15MinutosDaRecusa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(solicitacaoRepository.findFirstByMesaIdAndUserIdOrderByCreatedAtDesc(1L, 2L))
                .thenReturn(Optional.of(solicitacaoRecusadaHa(Duration.ofMinutes(5))));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L));

        assertTrue(erro.getMessage().contains("10 minutos"));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void devePermitirNovaSolicitacaoApos15MinutosDaRecusa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(solicitacaoRepository.findFirstByMesaIdAndUserIdOrderByCreatedAtDesc(1L, 2L))
                .thenReturn(Optional.of(solicitacaoRecusadaHa(Duration.ofMinutes(15))));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));
        when(solicitacaoRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L);

        assertTrue(eventosPublicados.stream().anyMatch(evento -> evento instanceof NotificacaoDeUsuarioEvent notificacao
                && notificacao.usuarioIds().equals(List.of(1L))
                && notificacao.mensagem().type() == TipoMensagemDoCanal.SOLICITACAO_ENTRADA_RECEBIDA));
        assertEquals(StatusSolicitacao.PENDENTE, resultado.status());
    }

    @Test
    void deveInformarSegundosRestantesNaSolicitacaoRecusada() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(solicitacaoRepository.findFirstByMesaIdAndUserIdOrderByCreatedAtDesc(1L, 2L))
                .thenReturn(Optional.of(solicitacaoRecusadaHa(Duration.ofMinutes(14))));

        var resultado = service.buscarMinhaSolicitacao(1L, 2L);

        assertEquals(60, resultado.segundosAteNovaSolicitacao());
    }

    @Test
    void devePermitirMestreVerFichaDeParticipanteDaPropriaMesa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));

        var ficha = service.buscarFichaDeParticipante(1L, 100L, 1L);

        assertEquals("Thorn", ficha.name());
    }

    @Test
    void devePermitirMestreVerHistoricoDeRolagensDaFichaDeParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        Personagem personagem = personagemDoJogador(2L, TipoJogador.PLAYER);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L)).thenReturn(Optional.of(personagem));
        when(rolagemDeFichaRepository.historico(100L)).thenReturn(List.of(
                new RolagemDeFicha(personagem, TipoRolagemFicha.VIDA, "Vida máxima +7", "1d8+2", "5", 7, AGORA)));

        var historico = service.buscarRolagensDeFichaDeParticipante(1L, 100L, 1L);

        assertEquals(1, historico.size());
        assertEquals(List.of(5), historico.get(0).resultados());
        assertEquals(7, historico.get(0).total());
    }

    @Test
    void devePermitirMestreVerFotoDaFichaDeParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        FotoDoPersonagemDto foto = new FotoDoPersonagemDto("image/webp", new byte[]{1, 2, 3});
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L)).thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));
        when(fotoDoPersonagemService.buscarDePersonagem(100L)).thenReturn(Optional.of(foto));

        assertEquals(Optional.of(foto), service.buscarFotoDeParticipante(1L, 100L, 1L));
    }

    @Test
    void devePermitirJogadorDaMesaVerFotoDaFichaDeOutroParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        mesa.getParticipants().add(new Participante(3L, "maria", "JOGADOR", 200L));
        FotoDoPersonagemDto foto = new FotoDoPersonagemDto("image/webp", new byte[]{1, 2, 3});
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L)).thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));
        when(fotoDoPersonagemService.buscarDePersonagem(100L)).thenReturn(Optional.of(foto));

        assertEquals(Optional.of(foto), service.buscarFotoDeParticipante(1L, 100L, 3L));
    }

    @Test
    void deveNegarFotoDaFichaParaQuemNaoParticipaDaMesa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(AccessDeniedException.class, () -> service.buscarFotoDeParticipante(1L, 100L, 9L));
        verifyNoInteractions(fotoDoPersonagemService);
    }

    @Test
    void deveNegarJogadorVerHistoricoDeRolagensDeOutroParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(AccessDeniedException.class, () -> service.buscarRolagensDeFichaDeParticipante(1L, 100L, 2L));
        verifyNoInteractions(rolagemDeFichaRepository);
    }

    @Test
    void devePermitirJogadorDaMesaVerFichaDeOutroParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        mesa.getParticipants().add(new Participante(3L, "maria", "JOGADOR", 200L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L)).thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));

        assertEquals("Thorn", service.buscarFichaDeParticipante(1L, 100L, 3L).name());
    }

    @Test
    void deveNegarFichaDeParticipanteParaQuemNaoParticipaDaMesa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(AccessDeniedException.class, () -> service.buscarFichaDeParticipante(1L, 100L, 9L));
        verify(personagemRepository, never()).findById(any());
    }

    @Test
    void naoDeveAbrirFichaQueNaoPertenceAUmJogadorDaMesa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", 300L));
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarFichaDeParticipante(1L, 300L, 2L));
        verify(personagemRepository, never()).findById(any());
    }

    @Test
    void deveNegarMestreVerFichaDePersonagemQueNaoEstaNaMesa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarFichaDeParticipante(1L, 100L, 1L));
        verify(personagemRepository, never()).findById(any());
    }

    @Test
    void deveMontarFichaDoJogadorComBonusIndividuaisSemHerancaEntreAtributoEPericia() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        Personagem personagem = personagemDoJogador(2L, TipoJogador.PLAYER);
        personagem.setAttributes(new Atributos(16, 14, 10, 10, 10, 9));
        personagem.getSalvaguardas().put(Atributo.FORCA, 3);
        personagem.getSkills().put("furtividade", 6);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L)).thenReturn(Optional.of(personagem));

        var ficha = service.buscarFichaDoJogadorNaMesa(1L, 2L);

        assertEquals("joao", ficha.nomeJogador());
        assertEquals("Thorn", ficha.nomePersonagem());
        assertEquals(6, ficha.modificadorDeAtributo(Atributo.FORCA));
        assertEquals(3, ficha.modificadorDePericia(Pericia.ATLETISMO));
        assertEquals(8, ficha.modificadorDePericia(Pericia.FURTIVIDADE));
        assertEquals(-1, ficha.modificadorDeAtributo(Atributo.CARISMA));
    }

    @Test
    void deveRecusarFichaDeQuemNaoEJogadorDaMesaOuNaoTemPersonagem() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));
        mesa.getParticipants().add(new Participante(3L, "maria", "JOGADOR", null));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class, () -> service.buscarFichaDoJogadorNaMesa(1L, 1L));
        assertThrows(RegraDeNegocioException.class, () -> service.buscarFichaDoJogadorNaMesa(1L, 3L));
        assertThrows(RegraDeNegocioException.class, () -> service.buscarFichaDoJogadorNaMesa(1L, 99L));
    }

    @Test
    void deveEntregarAFichaDoNpcVinculadoAMesaAoMestre() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));
        mesa.getNpcIds().add(200L);
        Personagem goblin = personagemDoJogador(1L, TipoJogador.MONSTER);
        goblin.setId(200L);
        goblin.setName("Goblin");
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(200L)).thenReturn(Optional.of(goblin));

        var ficha = service.buscarFichaDeNpcDaMesa(1L, 200L, 1L);

        assertEquals(1L, ficha.jogadorId());
        assertEquals("gandalf", ficha.nomeJogador());
        assertEquals(200L, ficha.personagemId());
        assertEquals("Goblin", ficha.nomePersonagem());
    }

    @Test
    void deveRecusarFichaDeNpcParaQuemNaoEOMestreOuNpcNaoVinculado() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getNpcIds().add(200L);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(AccessDeniedException.class, () -> service.buscarFichaDeNpcDaMesa(1L, 200L, 2L));
        assertThrows(RegraDeNegocioException.class, () -> service.buscarFichaDeNpcDaMesa(1L, 300L, 1L));
    }

    @Test
    void deveAceitarComoAlvoDeStatusAFichaEmUsoDeUmJogadorEAFichaDoMestre() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L)).thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));
        Personagem goblin = personagemDoJogador(1L, TipoJogador.MONSTER);
        goblin.setId(200L);
        goblin.setName("Goblin");
        when(personagemRepository.findById(200L)).thenReturn(Optional.of(goblin));

        var doJogador = service.buscarAlvoDeStatus(1L, 100L);
        var doMestre = service.buscarAlvoDeStatus(1L, 200L);

        assertEquals("Thorn", doJogador.nome());
        assertFalse(doJogador.doMestre());
        assertEquals(2L, doJogador.donoId());
        assertEquals("Goblin", doMestre.nome());
        assertTrue(doMestre.doMestre());
    }

    @Test
    void deveRecusarComoAlvoDeStatusFichaDeOutraPessoaOuForaDeUso() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        Personagem reserva = personagemDoJogador(2L, TipoJogador.PLAYER);
        reserva.setId(101L);
        Personagem deOutro = personagemDoJogador(3L, TipoJogador.PLAYER);
        deOutro.setId(102L);
        when(personagemRepository.findById(101L)).thenReturn(Optional.of(reserva));
        when(personagemRepository.findById(102L)).thenReturn(Optional.of(deOutro));
        when(personagemRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RegraDeNegocioException.class, () -> service.buscarAlvoDeStatus(1L, 101L));
        assertThrows(RegraDeNegocioException.class, () -> service.buscarAlvoDeStatus(1L, 102L));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarAlvoDeStatus(1L, 999L));
    }

    @Test
    void deveEncerrarERemoverAsMesasDoMestreEATirarOJogadorDasDemais() {
        Mesa propria = mesaAbertaDoMestre(7L);
        propria.setId(10L);
        Mesa alheia = mesaAbertaDoMestre(1L);
        alheia.setId(20L);
        alheia.getParticipants().add(new Participante(7L, "joao", "JOGADOR", 100L));
        alheia.getParticipants().add(new Participante(3L, "maria", "JOGADOR", null));
        when(mesaRepository.findByMasterId(7L)).thenReturn(java.util.List.of(propria));
        when(mesaRepository.findByParticipantsUserId(7L)).thenReturn(java.util.List.of(alheia));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.removerVinculosDoUsuario(7L);

        verify(solicitacaoRepository).deleteByMesaId(10L);
        verify(mesaRepository).delete(propria);
        verify(solicitacaoRepository).deleteByUserId(7L);
        assertEquals(1, alheia.getParticipants().size());
        assertEquals(3L, alheia.getParticipants().get(0).getUserId());
        assertTrue(eventosPublicados.contains(new MesaStatusAlteradoEvent(10L, StatusMesa.ENCERRADA)));
        assertTrue(eventosPublicados.contains(new ParticipanteRemovidoEvent(20L, 7L, "joao", false)));
    }

    @Test
    void deveIncluirJogadorConvidadoPeloMestreAceitandoSolicitacaoPendente() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        SolicitacaoEntrada pendente = new SolicitacaoEntrada(1L, 2L, "joao", 100L);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L)).thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));
        when(solicitacaoRepository.findFirstByMesaIdAndUserIdOrderByCreatedAtDesc(1L, 2L))
                .thenReturn(Optional.of(pendente));
        when(solicitacaoRepository.save(pendente)).thenReturn(pendente);

        service.incluirJogadorConvidadoPeloMestre(1L, 2L, "joao", 100L);

        assertTrue(mesa.getParticipants().stream().anyMatch(p -> p.getUserId().equals(2L)));
        assertEquals(StatusSolicitacao.ACEITA, pendente.getStatus());
        assertTrue(eventosPublicados.contains(new ParticipantesAlteradosEvent(1L)));
    }

    @Test
    void deveRecusarConvidadoPeloMestreQuandoAMesaNaoEstaAbertaOuEleJaParticipa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class,
                () -> service.incluirJogadorConvidadoPeloMestre(1L, 2L, "joao", 100L));

        mesa.getParticipants().clear();
        mesa.setStatus(StatusMesa.EM_ANDAMENTO);
        assertThrows(RegraDeNegocioException.class,
                () -> service.incluirJogadorConvidadoPeloMestre(1L, 2L, "joao", 100L));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveExigirPersonagemProprioDoConvidado() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(personagemRepository.findById(100L)).thenReturn(Optional.of(personagemDoJogador(9L, TipoJogador.PLAYER)));

        assertThrows(AccessDeniedException.class,
                () -> service.incluirJogadorConvidadoPeloMestre(1L, 2L, "joao", 100L));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveSincronizarONomeDoUsuarioRenomeadoNasMesasENasSolicitacoesPendentes() {
        Mesa mesaDoMestre = mesaAbertaDoMestre(1L);
        mesaDoMestre.setMasterName("gandalf");
        mesaDoMestre.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));
        Mesa mesaComoJogador = mesaAbertaDoMestre(5L);
        mesaComoJogador.setId(2L);
        mesaComoJogador.getParticipants().add(new Participante(5L, "saruman", "MESTRE", null));
        mesaComoJogador.getParticipants().add(new Participante(1L, "gandalf", "JOGADOR", 100L));
        SolicitacaoEntrada pendente = new SolicitacaoEntrada(3L, 1L, "gandalf", 100L);
        when(mesaRepository.findByMasterId(1L)).thenReturn(List.of(mesaDoMestre));
        when(mesaRepository.findByParticipantsUserId(1L)).thenReturn(List.of(mesaDoMestre, mesaComoJogador));
        when(solicitacaoRepository.findByUserIdAndStatus(1L, StatusSolicitacao.PENDENTE)).thenReturn(List.of(pendente));

        service.aoRenomearUsuario(new UsuarioRenomeadoEvent(1L, "gandalf", "mithrandir"));

        assertEquals("mithrandir", mesaDoMestre.getMasterName());
        assertEquals("mithrandir", mesaDoMestre.getParticipants().get(0).getDisplayName());
        assertEquals("saruman", mesaComoJogador.getParticipants().get(0).getDisplayName());
        assertEquals("mithrandir", mesaComoJogador.getParticipants().get(1).getDisplayName());
        assertEquals("mithrandir", pendente.getDisplayName());
        assertEquals(List.of(new ParticipantesAlteradosEvent(1L), new ParticipantesAlteradosEvent(2L)),
                eventosPublicados.stream().filter(ParticipantesAlteradosEvent.class::isInstance).toList());
    }

    @Test
    void deveAvisarAsMesasDoUsuarioQuandoAFotoDePerfilMuda() {
        Mesa mesaDoMestre = mesaAbertaDoMestre(1L);
        Mesa mesaComoJogador = mesaAbertaDoMestre(5L);
        mesaComoJogador.setId(2L);
        when(mesaRepository.findByMasterId(1L)).thenReturn(List.of(mesaDoMestre));
        when(mesaRepository.findByParticipantsUserId(1L)).thenReturn(List.of(mesaDoMestre, mesaComoJogador));

        service.aoAlterarFotoDePerfil(new FotoDePerfilAlteradaEvent(1L));

        assertEquals(List.of(new ParticipantesAlteradosEvent(1L), new ParticipantesAlteradosEvent(2L)), eventosPublicados);
    }

    @Test
    void deveInformarQuandoAFotoDePerfilDeCadaParticipanteMudou() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));
        mesa.getParticipants().add(new Participante(2L, "frodo", "JOGADOR", 100L));
        LocalDateTime fotoDoFrodo = LocalDateTime.of(2026, 12, 1, 10, 0);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(fotoDePerfilService.atualizacoes(Set.of(1L, 2L))).thenReturn(Map.of(2L, fotoDoFrodo));

        MesaResponseDto resposta = service.buscarPorId(1L);

        assertNull(resposta.participants().get(0).fotoAtualizadaEm());
        assertEquals(fotoDoFrodo, resposta.participants().get(1).fotoAtualizadaEm());
    }

    private Mesa mesaAbertaDoMestre(Long masterId) {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(masterId);
        mesa.setStatus(StatusMesa.ABERTA);
        return mesa;
    }

    private static Usuario conta(Long id, String username, PapelUsuario papel) {
        Usuario usuario = new Usuario(username, username + "@arcana.com", "hash", papel);
        usuario.setId(id);
        return usuario;
    }

    private Personagem personagemDoJogador(Long ownerId, TipoJogador kind) {
        Usuario owner = new Usuario("joao", "joao@arcana.com", "hash");
        owner.setId(ownerId);

        Personagem personagem = new Personagem();
        personagem.setId(100L);
        personagem.setName("Thorn");
        personagem.setKind(kind);
        personagem.setLevel(1);
        personagem.setHpMax(10);
        personagem.setHpCurrent(10);
        personagem.setArmorClass(10);
        personagem.setAttributes(new Atributos(10, 10, 10, 10, 10, 10));
        personagem.setOwner(owner);
        return personagem;
    }

    @Test
    void deveDerivarNomeDoMestreDoUsuarioAutenticado() {
        MesaRequestDto dto = new MesaRequestDto("Mesa dos Bravos", "Uma aventura épica");
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.criar(dto, conta(1L, "gandalf", PapelUsuario.MESTRE));

        assertEquals("gandalf", resultado.masterName());
        assertEquals(1L, resultado.masterId());
        assertEquals("MESTRE", resultado.participants().get(0).role());
        assertEquals("gandalf", resultado.participants().get(0).displayName());
    }

    @Test
    void deveCriarMesaJaComOsNpcsDoMestreVinculados() {
        MesaRequestDto dto = new MesaRequestDto("Mesa dos Bravos", null, List.of(100L, 101L, 100L));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(1L, TipoJogador.NPC_FRIENDLY)));
        when(personagemRepository.findById(101L))
                .thenReturn(Optional.of(personagemDoJogador(1L, TipoJogador.MONSTER)));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.criar(dto, conta(1L, "gandalf", PapelUsuario.MESTRE));

        assertEquals(List.of(100L, 101L), resultado.npcIds());
    }

    @Test
    void deveNegarCriacaoDeMesaComNpcDeOutroUsuarioOuFichaDeJogador() {
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(99L, TipoJogador.NPC_FRIENDLY)));
        when(personagemRepository.findById(200L))
                .thenReturn(Optional.of(personagemDoJogador(1L, TipoJogador.PLAYER)));

        assertThrows(AccessDeniedException.class, () -> service.criar(
                new MesaRequestDto("Mesa", null, List.of(100L)), conta(1L, "gandalf", PapelUsuario.MESTRE)));
        assertThrows(IllegalArgumentException.class, () -> service.criar(
                new MesaRequestDto("Mesa", null, List.of(200L)), conta(1L, "gandalf", PapelUsuario.MESTRE)));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveNegarCriacaoDeMesaPorContaDeJogador() {
        MesaRequestDto dto = new MesaRequestDto("Mesa dos Bravos", "Uma aventura épica");

        assertThrows(AccessDeniedException.class,
                () -> service.criar(dto, conta(2L, "joao", PapelUsuario.JOGADOR)));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void devePublicarEventoAoEncerrarMesa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.atualizarStatus(1L, StatusMesa.ENCERRADA, 1L);

        assertEquals(List.of(new MesaStatusAlteradoEvent(1L, StatusMesa.ENCERRADA)), eventosPublicados);
    }

    @Test
    void devePermitirPausarERetomarAMesa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.atualizarStatus(1L, StatusMesa.PAUSADA, 1L);
        var retomada = service.atualizarStatus(1L, StatusMesa.EM_ANDAMENTO, 1L);

        assertEquals(StatusMesa.EM_ANDAMENTO, retomada.status());
        assertEquals(List.of(
                new MesaStatusAlteradoEvent(1L, StatusMesa.PAUSADA),
                new MesaStatusAlteradoEvent(1L, StatusMesa.EM_ANDAMENTO)), eventosPublicados);
    }

    @Test
    void deveNegarReaberturaDeMesaEncerrada() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setStatus(StatusMesa.ENCERRADA);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        for (StatusMesa status : List.of(StatusMesa.ABERTA, StatusMesa.EM_ANDAMENTO, StatusMesa.PAUSADA)) {
            assertThrows(RegraDeNegocioException.class, () -> service.atualizarStatus(1L, status, 1L));
        }
        assertEquals(StatusMesa.ENCERRADA, mesa.getStatus());
        verify(mesaRepository, never()).save(any());
        assertTrue(eventosPublicados.isEmpty());
    }

    @Test
    void naoDevePublicarEventoQuandoStatusNaoMuda() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        service.atualizarStatus(1L, StatusMesa.ABERTA, 1L);

        verify(mesaRepository, never()).save(any());
        assertTrue(eventosPublicados.isEmpty());
    }

    @Test
    void deveNegarAlteracaoSemStatus() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        assertThrows(IllegalArgumentException.class, () -> service.atualizarStatus(1L, null, 1L));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveNegarSolicitacaoDeEntradaEmMesaPausada() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setStatus(StatusMesa.PAUSADA);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class,
                () -> service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void devePermitirChatDeParticipanteEmMesaPausadaInformandoOStatus() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setStatus(StatusMesa.PAUSADA);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        var acesso = service.validarAcessoAoChat(1L, conta(2L, "joao", PapelUsuario.JOGADOR));

        assertEquals(StatusMesa.PAUSADA, acesso.statusMesa());
    }

    @Test
    void devePermitirMestreExcluirMesaSemSessaoAtiva() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        service.deletar(1L, 1L);

        verify(mesaRepository).delete(mesa);
    }

    @Test
    void deveNegarExclusaoDeMesaComSessaoAtiva() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        mesasComSessaoAtiva.add(1L);

        assertThrows(RegraDeNegocioException.class, () -> service.deletar(1L, 1L));
        verify(mesaRepository, never()).delete(any());
    }

    @Test
    void deveNegarAlteracaoDeStatusPorQuemNaoEhMestre() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);
        mesa.setStatus(StatusMesa.ABERTA);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RuntimeException.class,
                () -> service.atualizarStatus(1L, StatusMesa.EM_ANDAMENTO, 2L));
    }

    @Test
    void deveNegarExclusaoPorQuemNaoEhMestre() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(AccessDeniedException.class, () -> service.deletar(1L, 2L));
        verify(mesaRepository, never()).delete(any());
    }

    @Test
    void deveListarAsSolicitacoesPendentesDasMesasDoMestre() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        when(mesaRepository.findByMasterId(1L)).thenReturn(List.of(mesa));
        when(solicitacaoRepository.findByMesaIdAndStatusOrderByCreatedAtAsc(mesa.getId(), StatusSolicitacao.PENDENTE))
                .thenReturn(List.of(new SolicitacaoEntrada(mesa.getId(), 2L, "joao", 100L)));

        var pendentes = service.listarSolicitacoesPendentesDoMestre(1L);

        assertEquals(1, pendentes.size());
        assertEquals("joao", pendentes.get(0).displayName());
    }

    @Test
    void deveCriarSolicitacaoPendenteSemAdicionarParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));
        when(solicitacaoRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L);

        assertTrue(eventosPublicados.stream().anyMatch(evento -> evento instanceof NotificacaoDeUsuarioEvent notificacao
                && notificacao.usuarioIds().equals(List.of(1L))
                && notificacao.mensagem().type() == TipoMensagemDoCanal.SOLICITACAO_ENTRADA_RECEBIDA));
        assertEquals(StatusSolicitacao.PENDENTE, resultado.status());
        assertEquals(100L, resultado.characterId());
        assertTrue(mesa.getParticipants().isEmpty());
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveNegarSolicitacaoDeContaDeMestre() {
        assertThrows(AccessDeniedException.class,
                () -> service.solicitarEntrada(1L, conta(3L, "saruman", PapelUsuario.MESTRE), 100L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarSolicitacaoQuandoMesaNaoEstaAberta() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setStatus(StatusMesa.EM_ANDAMENTO);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class,
                () -> service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarSolicitacaoDeQuemJaParticipa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class,
                () -> service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarSegundaSolicitacaoEnquantoHouverUmaPendente() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(solicitacaoRepository.existsByMesaIdAndUserIdAndStatus(1L, 2L, StatusSolicitacao.PENDENTE))
                .thenReturn(true);

        assertThrows(RegraDeNegocioException.class,
                () -> service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarSolicitacaoComPersonagemDeOutroUsuario() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(99L, TipoJogador.PLAYER)));

        assertThrows(AccessDeniedException.class,
                () -> service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarSolicitacaoComPersonagemQueNaoEhDoTipoJogador() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.MONSTER)));

        assertThrows(IllegalArgumentException.class,
                () -> service.solicitarEntrada(1L, conta(2L, "joao", PapelUsuario.JOGADOR), 100L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveRetornarUltimaSolicitacaoDoProprioUsuario() {
        SolicitacaoEntrada solicitacao = new SolicitacaoEntrada(1L, 2L, "joao", 100L);
        solicitacao.setStatus(StatusSolicitacao.RECUSADA);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(solicitacaoRepository.findFirstByMesaIdAndUserIdOrderByCreatedAtDesc(1L, 2L))
                .thenReturn(Optional.of(solicitacao));

        var resultado = service.buscarMinhaSolicitacao(1L, 2L);

        assertEquals(StatusSolicitacao.RECUSADA, resultado.status());
    }

    @Test
    void deveNegarTrocaDePersonagemDeQuemNaoParticipa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        assertThrows(RegraDeNegocioException.class,
                () -> service.trocarPersonagem(1L, 2L, 100L));
        verify(mesaRepository, never()).save(any());
    }

    private SolicitacaoEntrada solicitacaoPendente(Long mesaId) {
        SolicitacaoEntrada solicitacao = new SolicitacaoEntrada(mesaId, 2L, "joao", 100L);
        solicitacao.setId(50L);
        return solicitacao;
    }

    @Test
    void deveListarSolicitacoesPendentesParaOMestre() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(solicitacaoRepository.findByMesaIdAndStatusOrderByCreatedAtAsc(1L, StatusSolicitacao.PENDENTE))
                .thenReturn(List.of(solicitacaoPendente(1L)));

        var resultado = service.listarSolicitacoesPendentes(1L, 1L);

        assertEquals(1, resultado.size());
        assertEquals(StatusSolicitacao.PENDENTE, resultado.get(0).status());
    }

    @Test
    void deveNegarListagemDeSolicitacoesPorQuemNaoEhMestre() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        assertThrows(AccessDeniedException.class, () -> service.listarSolicitacoesPendentes(1L, 2L));
        verify(solicitacaoRepository, never()).findByMesaIdAndStatusOrderByCreatedAtAsc(any(), any());
    }

    @Test
    void deveAdicionarParticipanteAoAceitarSolicitacao() {
        Mesa mesa = mesaAbertaDoMestre(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(solicitacaoRepository.findById(50L)).thenReturn(Optional.of(solicitacaoPendente(1L)));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));
        when(solicitacaoRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.aceitarSolicitacao(1L, 50L, 1L);

        assertEquals(StatusSolicitacao.ACEITA, resultado.status());
        assertNotNull(resultado.decidedAt());
        assertEquals(1, mesa.getParticipants().size());
        assertEquals(2L, mesa.getParticipants().get(0).getUserId());
        assertEquals(100L, mesa.getParticipants().get(0).getCharacterId());
        assertEquals(List.of(new ParticipantesAlteradosEvent(1L)), eventosPublicados);
        verify(mesaRepository).save(mesa);
    }

    @Test
    void deveRecusarSolicitacaoSemAdicionarParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(solicitacaoRepository.findById(50L)).thenReturn(Optional.of(solicitacaoPendente(1L)));
        when(solicitacaoRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.recusarSolicitacao(1L, 50L, 1L);

        assertEquals(StatusSolicitacao.RECUSADA, resultado.status());
        assertNotNull(resultado.decidedAt());
        assertTrue(mesa.getParticipants().isEmpty());
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveNegarDecisaoDeSolicitacaoPorQuemNaoEhMestre() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        assertThrows(AccessDeniedException.class, () -> service.aceitarSolicitacao(1L, 50L, 2L));
        assertThrows(AccessDeniedException.class, () -> service.recusarSolicitacao(1L, 50L, 2L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarDecisaoDeSolicitacaoJaDecidida() {
        SolicitacaoEntrada solicitacao = solicitacaoPendente(1L);
        solicitacao.setStatus(StatusSolicitacao.RECUSADA);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(solicitacaoRepository.findById(50L)).thenReturn(Optional.of(solicitacao));

        assertThrows(RegraDeNegocioException.class, () -> service.aceitarSolicitacao(1L, 50L, 1L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarDecisaoDeSolicitacaoDeOutraMesa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));
        when(solicitacaoRepository.findById(50L)).thenReturn(Optional.of(solicitacaoPendente(9L)));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.aceitarSolicitacao(1L, 50L, 1L));
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarAceiteQuandoMesaNaoEstaMaisAberta() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setStatus(StatusMesa.EM_ANDAMENTO);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(solicitacaoRepository.findById(50L)).thenReturn(Optional.of(solicitacaoPendente(1L)));

        assertThrows(RegraDeNegocioException.class, () -> service.aceitarSolicitacao(1L, 50L, 1L));
        assertTrue(mesa.getParticipants().isEmpty());
        verify(solicitacaoRepository, never()).save(any());
    }

    @Test
    void deveNegarSaidaDoMestre() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class, () -> service.sair(1L, 1L));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void devePermitirJogadorSairDaMesa() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", null));

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.sair(1L, 2L);

        assertTrue(resultado.participants().isEmpty());
        assertEquals(List.of(new ParticipanteRemovidoEvent(1L, 2L, "joao", false)), eventosPublicados);
    }

    @Test
    void deveNegarSaidaDeQuemNaoParticipaDaMesa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        assertThrows(RegraDeNegocioException.class, () -> service.sair(1L, 2L));
        verify(mesaRepository, never()).save(any());
        assertTrue(eventosPublicados.isEmpty());
    }

    @Test
    void devePermitirMestreRemoverJogadorDaMesa() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.removerParticipante(1L, 2L, 1L);

        assertEquals(1, resultado.participants().size());
        assertEquals(1L, resultado.participants().get(0).userId());
        assertEquals(List.of(new ParticipanteRemovidoEvent(1L, 2L, "joao", true)), eventosPublicados);
    }

    @Test
    void deveNegarJogadorRemoverOutroParticipante() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 100L));
        mesa.getParticipants().add(new Participante(3L, "maria", "JOGADOR", 200L));

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(AccessDeniedException.class, () -> service.removerParticipante(1L, 2L, 3L));
        assertEquals(2, mesa.getParticipants().size());
        assertTrue(eventosPublicados.isEmpty());
    }

    @Test
    void deveNegarMestreRemoverASiMesmo() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(1L, "gandalf", "MESTRE", null));

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class, () -> service.removerParticipante(1L, 1L, 1L));
        assertEquals(1, mesa.getParticipants().size());
    }

    @Test
    void deveInformarQuandoUsuarioRemovidoNaoParticipaDaMesa() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesaAbertaDoMestre(1L)));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.removerParticipante(1L, 2L, 1L));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void devePermitirParticipanteTrocarParaOutroPersonagemProprio() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.getParticipants().add(new Participante(2L, "joao", "JOGADOR", 50L));

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(2L, TipoJogador.PLAYER)));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.trocarPersonagem(1L, 2L, 100L);

        assertEquals(1, resultado.participants().size());
        assertEquals(100L, resultado.participants().get(0).characterId());
        assertEquals(List.of(new ParticipantesAlteradosEvent(1L)), eventosPublicados);
    }

    @Test
    void devePermitirMestreAssociarNpcProprio() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(1L, TipoJogador.NPC_FRIENDLY)));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.adicionarNpc(1L, 100L, 1L);

        assertTrue(resultado.npcIds().contains(100L));
    }

    @Test
    void deveNegarAssociarNpcPorQuemNaoEhMestre() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThrows(AccessDeniedException.class, () -> service.adicionarNpc(1L, 100L, 2L));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveNegarAssociarNpcQuePertenceAOutroUsuario() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(99L, TipoJogador.NPC_FRIENDLY)));

        assertThrows(AccessDeniedException.class, () -> service.adicionarNpc(1L, 100L, 1L));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveNegarAssociarPersonagemDoTipoJogadorComoNpc() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(personagemRepository.findById(100L))
                .thenReturn(Optional.of(personagemDoJogador(1L, TipoJogador.PLAYER)));

        assertThrows(IllegalArgumentException.class, () -> service.adicionarNpc(1L, 100L, 1L));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void devePermitirMestreRemoverNpc() {
        Mesa mesa = new Mesa();
        mesa.setId(1L);
        mesa.setMasterId(1L);
        mesa.getNpcIds().add(100L);

        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(mesaRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.removerNpc(1L, 100L, 1L);

        assertFalse(resultado.npcIds().contains(100L));
    }

    @Test
    void deveEncerrarPelaModeracaoAvisandoQueFoiAEquipe() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setId(10L);
        when(mesaRepository.findById(10L)).thenReturn(Optional.of(mesa));
        when(mesaRepository.save(mesa)).thenReturn(mesa);

        service.encerrarPelaModeracao(10L, "A equipe encerrou.");

        assertEquals(StatusMesa.ENCERRADA, mesa.getStatus());
        assertTrue(eventosPublicados.contains(new MesaStatusAlteradoEvent(10L, StatusMesa.ENCERRADA, "A equipe encerrou.")));
    }

    @Test
    void naoDeveEncerrarPelaModeracaoUmaMesaJaEncerrada() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setId(10L);
        mesa.setStatus(StatusMesa.ENCERRADA);
        when(mesaRepository.findById(10L)).thenReturn(Optional.of(mesa));

        assertThrows(RegraDeNegocioException.class, () -> service.encerrarPelaModeracao(10L, "x"));
        verify(mesaRepository, never()).save(any());
    }

    @Test
    void deveDerrubarASessaoAntesDeExcluirAMesaPelaModeracao() {
        Mesa mesa = mesaAbertaDoMestre(1L);
        mesa.setId(10L);
        mesasComSessaoAtiva.add(10L);
        when(mesaRepository.findById(10L)).thenReturn(Optional.of(mesa));

        service.excluirPelaModeracao(10L, "A equipe excluiu.");

        verify(mesaRepository).delete(mesa);
        assertEquals(new SessaoEncerradaPelaModeracaoEvent(10L, "A equipe excluiu."), eventosPublicados.get(0));
        assertTrue(eventosPublicados.contains(new MesaStatusAlteradoEvent(10L, StatusMesa.ENCERRADA, "A equipe excluiu.")));
    }
}
