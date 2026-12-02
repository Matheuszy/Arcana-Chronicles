package com.arcana.backend;

import com.arcana.backend.user.FotoDePerfilAlteradaEvent;
import com.arcana.backend.user.model.FotoDePerfil;
import com.arcana.backend.user.repository.FotoDePerfilRepository;
import com.arcana.backend.user.service.FotoDePerfilService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FotoDePerfilServiceTest {

    private static final Instant AGORA = Instant.parse("2026-11-30T12:00:00Z");

    @Mock
    private FotoDePerfilRepository fotoRepository;

    private final List<Object> eventosPublicados = new ArrayList<>();
    private FotoDePerfilService service;

    @BeforeEach
    void setUp() {
        service = new FotoDePerfilService(fotoRepository, Clock.fixed(AGORA, ZoneOffset.UTC), eventosPublicados::add);
    }

    private static byte[] png(int tamanho) {
        byte[] conteudo = new byte[tamanho];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        System.arraycopy(assinatura, 0, conteudo, 0, assinatura.length);
        return conteudo;
    }

    @Test
    void deveGuardarAFotoDePerfilDoProprioUsuario() {
        when(fotoRepository.findById(1L)).thenReturn(Optional.empty());

        service.salvar(1L, 1L, new ByteArrayInputStream(png(1024)));

        ArgumentCaptor<FotoDePerfil> salva = ArgumentCaptor.forClass(FotoDePerfil.class);
        verify(fotoRepository).save(salva.capture());
        assertEquals(1L, salva.getValue().getUsuarioId());
        assertEquals("image/png", salva.getValue().getTipo());
        assertEquals(LocalDateTime.of(2026, 11, 30, 12, 0), salva.getValue().getAtualizadaEm());
        assertEquals(List.of(new FotoDePerfilAlteradaEvent(1L)), eventosPublicados);
    }

    @Test
    void deveAvisarQueAFotoMudouAoRemover() {
        service.remover(1L, 1L);

        verify(fotoRepository).deleteById(1L);
        assertEquals(List.of(new FotoDePerfilAlteradaEvent(1L)), eventosPublicados);
    }

    @Test
    void naoDeveConsultarFotosSemUsuarios() {
        assertTrue(service.atualizacoes(List.of()).isEmpty());
        verifyNoInteractions(fotoRepository);
    }

    @Test
    void deveNegarAlterarAFotoDeOutroUsuario() {
        assertThrows(AccessDeniedException.class, () -> service.salvar(1L, 2L, new ByteArrayInputStream(png(1024))));
        assertThrows(AccessDeniedException.class, () -> service.remover(1L, 2L));
        verify(fotoRepository, never()).save(any());
        verify(fotoRepository, never()).deleteById(any());
    }

    @Test
    void deveRecusarFotoGrandeDemaisOuQueNaoSejaImagem() {
        IllegalArgumentException grande = assertThrows(IllegalArgumentException.class,
                () -> service.salvar(1L, 1L, new ByteArrayInputStream(png(FotoDePerfilService.TAMANHO_MAXIMO_EM_BYTES + 1))));
        IllegalArgumentException texto = assertThrows(IllegalArgumentException.class,
                () -> service.salvar(1L, 1L, new ByteArrayInputStream("nao sou imagem".getBytes())));

        assertEquals("A foto deve ter no máximo 200 KB.", grande.getMessage());
        assertEquals("A foto deve ser uma imagem WebP, PNG ou JPEG.", texto.getMessage());
        verify(fotoRepository, never()).save(any());
    }

    @Test
    void deveRemoverAFotoDoProprioUsuario() {
        service.remover(1L, 1L);

        verify(fotoRepository).deleteById(1L);
    }
}
