package com.arcana.backend;

import com.arcana.backend.character.model.FotoDoPersonagem;
import com.arcana.backend.character.model.FormatoDeFoto;
import com.arcana.backend.character.repository.FotoDoPersonagemRepository;
import com.arcana.backend.character.service.FotoDoPersonagemService;
import com.arcana.backend.character.service.PersonagemService;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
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
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FotoDoPersonagemServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 10, 0);
    private static final byte[] WEBP = imagemWebp(64);
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};

    @Mock
    private FotoDoPersonagemRepository fotoRepository;

    @Mock
    private PersonagemService personagemService;

    private FotoDoPersonagemService service;

    @BeforeEach
    void setUp() {
        service = new FotoDoPersonagemService(fotoRepository, personagemService,
                Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private static byte[] imagemWebp(int tamanho) {
        byte[] conteudo = new byte[tamanho];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 0, 4);
        System.arraycopy("WEBP".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 8, 4);
        return conteudo;
    }

    private static InputStream corpo(byte[] conteudo) {
        return new ByteArrayInputStream(conteudo);
    }

    private FotoDoPersonagem fotoSalva() {
        ArgumentCaptor<FotoDoPersonagem> salva = ArgumentCaptor.forClass(FotoDoPersonagem.class);
        verify(fotoRepository).save(salva.capture());
        return salva.getValue();
    }

    @Test
    void deveSalvarANovaFotoDoDonoComOFormatoDetectadoPeloConteudo() {
        when(fotoRepository.findById(7L)).thenReturn(Optional.empty());

        service.salvar(7L, 1L, corpo(WEBP));

        FotoDoPersonagem foto = fotoSalva();
        verify(personagemService).findAndValidateOwner(7L, 1L);
        assertEquals(7L, foto.getPersonagemId());
        assertEquals("image/webp", foto.getTipo());
        assertArrayEquals(WEBP, foto.getConteudo());
        assertEquals(AGORA, foto.getAtualizadaEm());
    }

    @Test
    void deveSubstituirAFotoAnterior() {
        FotoDoPersonagem anterior = new FotoDoPersonagem(7L, FormatoDeFoto.WEBP, WEBP, AGORA.minusDays(3));
        when(fotoRepository.findById(7L)).thenReturn(Optional.of(anterior));

        service.salvar(7L, 1L, corpo(JPEG));

        assertSame(anterior, fotoSalva());
        assertEquals("image/jpeg", anterior.getTipo());
        assertArrayEquals(JPEG, anterior.getConteudo());
        assertEquals(AGORA, anterior.getAtualizadaEm());
    }

    @Test
    void deveAceitarPngEJpeg() {
        assertEquals(Optional.of(FormatoDeFoto.PNG), FormatoDeFoto.detectar(PNG));
        assertEquals(Optional.of(FormatoDeFoto.JPEG), FormatoDeFoto.detectar(JPEG));
        assertEquals(Optional.of(FormatoDeFoto.WEBP), FormatoDeFoto.detectar(WEBP));
    }

    @Test
    void deveAceitarFotoNoLimiteDeTamanho() {
        when(fotoRepository.findById(7L)).thenReturn(Optional.empty());

        service.salvar(7L, 1L, corpo(imagemWebp(FotoDoPersonagemService.TAMANHO_MAXIMO_EM_BYTES)));

        assertEquals(FotoDoPersonagemService.TAMANHO_MAXIMO_EM_BYTES, fotoSalva().getConteudo().length);
    }

    @Test
    void deveRecusarFotoAcimaDoLimiteDeTamanho() {
        var erro = assertThrows(IllegalArgumentException.class, () -> service.salvar(7L, 1L,
                corpo(imagemWebp(FotoDoPersonagemService.TAMANHO_MAXIMO_EM_BYTES + 1))));

        assertEquals("A foto deve ter no máximo 200 KB.", erro.getMessage());
        verify(fotoRepository, never()).save(any());
    }

    @Test
    void deveRecusarConteudoQueNaoEhImagemSuportada() {
        byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>".getBytes(StandardCharsets.UTF_8);
        byte[] gif = Arrays.copyOf("GIF89a".getBytes(StandardCharsets.US_ASCII), 16);

        assertThrows(IllegalArgumentException.class, () -> service.salvar(7L, 1L, corpo(svg)));
        assertThrows(IllegalArgumentException.class, () -> service.salvar(7L, 1L, corpo(gif)));
        assertThrows(IllegalArgumentException.class, () -> service.salvar(7L, 1L, corpo(new byte[0])));
        assertThrows(IllegalArgumentException.class, () -> service.salvar(7L, 1L, corpo(Arrays.copyOf(WEBP, 10))));
        verify(fotoRepository, never()).save(any());
    }

    @Test
    void deveNegarSalvarBuscarERemoverFotoDePersonagemDeOutroUsuario() {
        when(personagemService.findAndValidateOwner(7L, 2L)).thenThrow(new AccessDeniedException("negado"));

        assertThrows(AccessDeniedException.class, () -> service.salvar(7L, 2L, corpo(WEBP)));
        assertThrows(AccessDeniedException.class, () -> service.buscar(7L, 2L));
        assertThrows(AccessDeniedException.class, () -> service.remover(7L, 2L));
        verifyNoInteractions(fotoRepository);
    }

    @Test
    void deveResponderNaoEncontradoParaPersonagemInexistente() {
        when(personagemService.findAndValidateOwner(99L, 1L)).thenThrow(new RecursoNaoEncontradoException("x"));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar(99L, 1L));
        verifyNoInteractions(fotoRepository);
    }

    @Test
    void deveBuscarAFotoDoDonoOuNadaQuandoNaoHaFoto() {
        when(fotoRepository.findById(7L)).thenReturn(Optional.of(new FotoDoPersonagem(7L, FormatoDeFoto.PNG, PNG, AGORA)));
        when(fotoRepository.findById(8L)).thenReturn(Optional.empty());

        var foto = service.buscar(7L, 1L).orElseThrow();

        assertEquals("image/png", foto.tipo());
        assertArrayEquals(PNG, foto.conteudo());
        assertTrue(service.buscar(8L, 1L).isEmpty());
    }

    @Test
    void deveRemoverAFotoDoDono() {
        service.remover(7L, 1L);

        verify(personagemService).findAndValidateOwner(7L, 1L);
        verify(fotoRepository).deleteById(7L);
    }
}
