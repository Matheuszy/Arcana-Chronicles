package com.arcana.backend;

import com.arcana.backend.character.model.FormatoDeFoto;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.table.model.CapaDaMesa;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.repository.CapaDaMesaRepository;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.service.CapaDaMesaService;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.AcessoRoot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CapaDaMesaServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 1, 2, 10, 0);
    private static final Long MESA_ID = 7L;
    private static final Long MESTRE_ID = 1L;

    @Mock
    private CapaDaMesaRepository capaRepository;

    @Mock
    private MesaRepository mesaRepository;

    private CapaDaMesaService service;

    @BeforeEach
    void setUp() {
        service = new CapaDaMesaService(capaRepository, mesaRepository, new AcessoRoot("guardiao"),
                Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    static byte[] png(int largura, int altura) {
        byte[] conteudo = new byte[64];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        System.arraycopy(assinatura, 0, conteudo, 0, assinatura.length);
        conteudo[11] = 13;
        System.arraycopy("IHDR".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 12, 4);
        escreverInteiro(conteudo, 16, largura);
        escreverInteiro(conteudo, 20, altura);
        return conteudo;
    }

    private static void escreverInteiro(byte[] destino, int posicao, int valor) {
        destino[posicao] = (byte) (valor >>> 24);
        destino[posicao + 1] = (byte) (valor >>> 16);
        destino[posicao + 2] = (byte) (valor >>> 8);
        destino[posicao + 3] = (byte) valor;
    }

    private static InputStream corpo(byte[] conteudo) {
        return new ByteArrayInputStream(conteudo);
    }

    private void mesaDoMestre() {
        Mesa mesa = new Mesa();
        mesa.setId(MESA_ID);
        mesa.setMasterId(MESTRE_ID);
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.of(mesa));
    }

    private static Usuario usuario(Long id, String username) {
        Usuario usuario = new Usuario(username, username + "@arcana.test", "hash");
        usuario.setId(id);
        return usuario;
    }

    private CapaDaMesa capaOculta() {
        CapaDaMesa capa = new CapaDaMesa(MESA_ID, FormatoDeFoto.PNG, png(800, 1200), 800, 1200, AGORA);
        capa.ocultarPorDenuncia();
        when(capaRepository.findById(MESA_ID)).thenReturn(Optional.of(capa));
        return capa;
    }

    private CapaDaMesa capaSalva() {
        ArgumentCaptor<CapaDaMesa> salva = ArgumentCaptor.forClass(CapaDaMesa.class);
        verify(capaRepository).save(salva.capture());
        return salva.getValue();
    }

    @Test
    void deveSalvarACapaDoMestreComFormatoEDimensoesLidosDoConteudo() {
        mesaDoMestre();
        byte[] conteudo = png(800, 1200);
        when(capaRepository.findById(MESA_ID)).thenReturn(Optional.empty());

        service.salvar(MESA_ID, MESTRE_ID, corpo(conteudo));

        CapaDaMesa capa = capaSalva();
        assertEquals(MESA_ID, capa.getMesaId());
        assertEquals("image/png", capa.getTipo());
        assertArrayEquals(conteudo, capa.getConteudo());
        assertEquals(800, capa.getLarguraPx());
        assertEquals(1200, capa.getAlturaPx());
        assertEquals(AGORA, capa.getAtualizadaEm());
    }

    @Test
    void deveSubstituirACapaAnterior() {
        mesaDoMestre();
        CapaDaMesa anterior = new CapaDaMesa(MESA_ID, FormatoDeFoto.PNG, png(600, 900), 600, 900,
                AGORA.minusDays(2));
        when(capaRepository.findById(MESA_ID)).thenReturn(Optional.of(anterior));

        service.salvar(MESA_ID, MESTRE_ID, corpo(png(1076, 1600)));

        assertSame(anterior, capaSalva());
        assertEquals(1076, anterior.getLarguraPx());
        assertEquals(AGORA, anterior.getAtualizadaEm());
    }

    @Test
    void deveImpedirQueQuemNaoEhOMestreMudeACapa() {
        mesaDoMestre();

        assertThrows(AccessDeniedException.class, () -> service.salvar(MESA_ID, 99L, corpo(png(800, 1200))));
        assertThrows(AccessDeniedException.class, () -> service.remover(MESA_ID, 99L));
        verify(capaRepository, never()).save(any());
        verify(capaRepository, never()).deleteById(any());
    }

    @Test
    void deveRecusarArquivoQueNaoEhImagem() {
        mesaDoMestre();

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.salvar(MESA_ID, MESTRE_ID, corpo("<svg onload=alert(1)>".getBytes())));

        assertEquals("A capa deve ser uma imagem WebP, PNG ou JPEG.", erro.getMessage());
        verify(capaRepository, never()).save(any());
    }

    @Test
    void deveRecusarCapaVaziaOuGrandeDemais() {
        mesaDoMestre();
        byte[] grandeDemais = new byte[CapaDaMesaService.TAMANHO_MAXIMO_EM_BYTES + 1];
        System.arraycopy(png(800, 1200), 0, grandeDemais, 0, 64);

        assertThrows(IllegalArgumentException.class, () -> service.salvar(MESA_ID, MESTRE_ID, corpo(new byte[0])));
        assertThrows(IllegalArgumentException.class, () -> service.salvar(MESA_ID, MESTRE_ID, corpo(grandeDemais)));
        verify(capaRepository, never()).save(any());
    }

    @Test
    void deveRecusarCapaDeitadaPequenaOuGrandeDemais() {
        mesaDoMestre();

        assertThrows(IllegalArgumentException.class, () -> service.salvar(MESA_ID, MESTRE_ID, corpo(png(1600, 900))));
        assertThrows(IllegalArgumentException.class, () -> service.salvar(MESA_ID, MESTRE_ID, corpo(png(200, 300))));
        assertThrows(IllegalArgumentException.class, () -> service.salvar(MESA_ID, MESTRE_ID, corpo(png(2000, 3000))));
        assertThrows(IllegalArgumentException.class, () -> service.salvar(MESA_ID, MESTRE_ID, corpo(png(800, 800))));
        verify(capaRepository, never()).save(any());
    }

    @Test
    void deveRemoverACapaQuandoOMestrePede() {
        mesaDoMestre();

        service.remover(MESA_ID, MESTRE_ID);

        verify(capaRepository).deleteById(MESA_ID);
    }

    @Test
    void deveAvisarQuandoAMesaNaoExiste() {
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar(MESA_ID, usuario(5L, "aventureiro")));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.salvar(MESA_ID, MESTRE_ID, corpo(png(800, 1200))));
    }

    @Test
    void naoDeveConsultarOBancoQuandoNaoHaMesasParaBuscarCapas() {
        assertEquals(Map.of(), service.estados(List.of()));
        verifyNoInteractions(capaRepository);
    }

    @Test
    void deveEsconderACapaDenunciadaDeQuemNaoEhMestreNemRoot() {
        mesaDoMestre();
        capaOculta();

        assertTrue(service.buscar(MESA_ID, usuario(5L, "aventureiro")).isEmpty());
        assertTrue(service.buscar(MESA_ID, usuario(MESTRE_ID, "mestre")).isPresent());
        assertTrue(service.buscar(MESA_ID, usuario(9L, "guardiao")).isPresent());
    }

    @Test
    void deveOcultarACapaDenunciadaEDevolverAVersaoDenunciada() {
        mesaDoMestre();
        CapaDaMesa capa = new CapaDaMesa(MESA_ID, FormatoDeFoto.PNG, png(800, 1200), 800, 1200, AGORA);
        when(capaRepository.findById(MESA_ID)).thenReturn(Optional.of(capa));

        assertEquals(AGORA, service.ocultarPorDenuncia(MESA_ID, 5L));
        assertTrue(capa.isOcultaPorDenuncia());
    }

    @Test
    void deveImpedirOMestreDeDenunciarAPropriaCapa() {
        mesaDoMestre();

        assertThrows(IllegalArgumentException.class, () -> service.ocultarPorDenuncia(MESA_ID, MESTRE_ID));
        verify(capaRepository, never()).save(any());
    }

    @Test
    void deveManterACapaOcultaQuandoOMestreATrocaDuranteAAnalise() {
        mesaDoMestre();
        CapaDaMesa capa = capaOculta();

        service.salvar(MESA_ID, MESTRE_ID, corpo(png(1076, 1600)));

        assertTrue(capa.isOcultaPorDenuncia());
    }

    @Test
    void deveLiberarOuRemoverACapaDepoisDaAnalise() {
        CapaDaMesa capa = capaOculta();

        service.liberarAposAnalise(MESA_ID);
        assertFalse(capa.isOcultaPorDenuncia());

        service.removerAposAnalise(MESA_ID);
        verify(capaRepository).delete(capa);
    }
}
