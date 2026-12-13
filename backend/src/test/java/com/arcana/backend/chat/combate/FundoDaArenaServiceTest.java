package com.arcana.backend.chat.combate;

import com.arcana.backend.chat.CombateChat;
import com.arcana.backend.chat.dice.RolagemDadosService;
import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.chat.sessao.MesaAtiva;
import com.arcana.backend.config.JacksonConfig;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.table.model.StatusMesa;
import com.arcana.backend.table.service.MesaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class FundoDaArenaServiceTest {

    private static final Long MESA = 1L;
    private static final Long MESTRE = 10L;
    private static final Long JOGADOR = 20L;
    private static final Instant AGORA = Instant.parse("2026-12-07T15:00:00Z");

    private CombatesVisiveis combatesVisiveis;
    private GerenciadorMesasAtivas mesasAtivas;
    private FundosDaArena fundos;
    private FundoDaArenaService service;
    private MesaAtiva mesa;

    @BeforeEach
    void setUp() {
        combatesVisiveis = mock(CombatesVisiveis.class);
        when(combatesVisiveis.ehMestre(MESA, MESTRE)).thenReturn(true);
        mesasAtivas = mock(GerenciadorMesasAtivas.class);
        fundos = mock(FundosDaArena.class);
        Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);
        CombateChat combateChat = new CombateChat(
                new CombateService(mock(MesaService.class), new RolagemDadosService(), relogio),
                new JacksonConfig().objectMapper());
        service = new FundoDaArenaService(combatesVisiveis, mesasAtivas, combateChat, fundos, relogio);

        mesa = new MesaAtiva(MESA, StatusMesa.EM_ANDAMENTO);
        Combate combate = new Combate("c1", "Combate 1", MESTRE, AGORA);
        combate.adicionarJogador(JOGADOR, "Aria", "Lyra", 0, 0);
        mesa.combate().iniciar(combate);
        when(mesasAtivas.buscar(MESA)).thenReturn(Optional.of(mesa));
    }

    private static ByteArrayInputStream corpo(byte[] conteudo) {
        return new ByteArrayInputStream(conteudo);
    }

    private Combate.Fundo fundoAtual() {
        return mesa.combate().retratoDe("c1").orElseThrow().fundo();
    }

    @Test
    void deveGuardarAImagemECalcularAGradePeloTamanhoDela() {
        byte[] imagem = DimensoesDaImagemTest.webpVp8x(2000, 1500);

        service.salvar(MESA, "c1", MESTRE, corpo(imagem));

        verify(fundos).salvar("c1", "image/webp", imagem, AGORA);
        assertEquals(new Combate.Fundo(2000, 1500, AGORA, 100, 0, 0, true), fundoAtual());
    }

    @Test
    void deveTirarOFundoDaArenaEApagarAImagem() {
        service.salvar(MESA, "c1", MESTRE, corpo(DimensoesDaImagemTest.webpVp8x(2000, 1500)));

        service.remover(MESA, "c1", MESTRE);

        assertNull(fundoAtual());
        verify(fundos).apagar("c1");
    }

    @Test
    void deveDeixarSoOMestreMudarOFundo() {
        assertThrows(AccessDeniedException.class,
                () -> service.salvar(MESA, "c1", JOGADOR, corpo(DimensoesDaImagemTest.webpVp8x(100, 100))));
        assertThrows(AccessDeniedException.class, () -> service.remover(MESA, "c1", JOGADOR));
        verifyNoInteractions(fundos);
    }

    @Test
    void deveRecusarArquivoQueNaoEhImagemGrandeDemaisOuSemTamanho() {
        assertEquals("O fundo deve ser uma imagem WebP, PNG ou JPEG.", assertThrows(IllegalArgumentException.class,
                () -> service.salvar(MESA, "c1", MESTRE, corpo("<svg/>".getBytes(StandardCharsets.UTF_8))))
                .getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> service.salvar(MESA, "c1", MESTRE, corpo(new byte[FundoDaArenaService.TAMANHO_MAXIMO_EM_BYTES + 1])));
        assertThrows(IllegalArgumentException.class,
                () -> service.salvar(MESA, "c1", MESTRE, corpo(DimensoesDaImagemTest.webpVp8x(5000, 100))));
        byte[] semCabecalho = DimensoesDaImagemTest.webpVp8x(100, 100);
        semCabecalho[12] = 'X';
        assertEquals("Não foi possível ler o tamanho da imagem.", assertThrows(IllegalArgumentException.class,
                () -> service.salvar(MESA, "c1", MESTRE, corpo(semCabecalho))).getMessage());
        verify(fundos, never()).salvar(anyString(), anyString(), any(), any());
        assertNull(fundoAtual());
    }

    @Test
    void deveExigirASessaoAbertaEMesaEmAndamento() {
        when(mesasAtivas.buscar(MESA)).thenReturn(Optional.empty());
        assertEquals("Abra a sessão da mesa para mudar a Arena.", assertThrows(IllegalStateException.class,
                () -> service.salvar(MESA, "c1", MESTRE, corpo(DimensoesDaImagemTest.webpVp8x(100, 100))))
                .getMessage());

        MesaAtiva pausada = new MesaAtiva(MESA, StatusMesa.PAUSADA);
        when(mesasAtivas.buscar(MESA)).thenReturn(Optional.of(pausada));
        assertThrows(IllegalStateException.class, () -> service.remover(MESA, "c1", MESTRE));
        verifyNoInteractions(fundos);
    }

    @Test
    void deveAvisarQuandoOCombateNaoExiste() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.salvar(MESA, "outro", MESTRE, corpo(DimensoesDaImagemTest.webpVp8x(100, 100))));
        verify(fundos, never()).salvar(eq("outro"), anyString(), any(), any());
    }

    @Test
    void naoDeveEntregarImagemQuandoOCombateNaoTemFundo() {
        Combate semFundo = new Combate("c1", "Combate 1", MESTRE, AGORA);
        when(combatesVisiveis.exigirVisivel(MESA, "c1", JOGADOR))
                .thenReturn(new CombatesVisiveis.CombateVisivel(semFundo.retrato(), false));

        assertTrue(service.buscar(MESA, "c1", JOGADOR).isEmpty());
        verifyNoInteractions(fundos);
    }

    @Test
    void deveGuardarOMapaEmPreparoSemEntregarAImagemAosJogadores() {
        service.salvar(MESA, "c1", MESTRE, corpo(DimensoesDaImagemTest.webpVp8x(2000, 1500)), true);

        RetratoDoCombate retrato = mesa.combate().retratoDe("c1").orElseThrow();
        assertTrue(retrato.fundo().emPreparo());
        when(combatesVisiveis.exigirVisivel(MESA, "c1", JOGADOR))
                .thenReturn(new CombatesVisiveis.CombateVisivel(retrato, false));
        when(combatesVisiveis.exigirVisivel(MESA, "c1", MESTRE))
                .thenReturn(new CombatesVisiveis.CombateVisivel(retrato, true));

        assertTrue(service.buscar(MESA, "c1", JOGADOR).isEmpty());
        service.buscar(MESA, "c1", MESTRE);

        verify(fundos, times(1)).buscar("c1");
    }
}
