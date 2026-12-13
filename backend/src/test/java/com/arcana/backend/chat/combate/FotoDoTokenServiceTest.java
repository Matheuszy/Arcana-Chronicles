package com.arcana.backend.chat.combate;

import com.arcana.backend.character.FotoDoPersonagemDto;
import com.arcana.backend.character.service.FotoDoPersonagemService;
import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.table.service.MesaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FotoDoTokenServiceTest {

    private static final Long MESA = 1L;
    private static final Long MESTRE = 10L;
    private static final Long ARIA = 20L;
    private static final Long CAEL = 40L;
    private static final FotoDoPersonagemDto FOTO_DA_LYRA = new FotoDoPersonagemDto("image/webp", new byte[]{1});
    private static final FotoDoPersonagemDto FOTO_DO_GOBLIN = new FotoDoPersonagemDto("image/webp", new byte[]{2});

    private FotoDoPersonagemService fotos;
    private ArmazemDeCombates armazem;
    private FotoDoTokenService service;
    private Combate combate;

    @BeforeEach
    void setUp() {
        MesaService mesaService = mock(MesaService.class);
        when(mesaService.mestreDaMesa(MESA)).thenReturn(MESTRE);
        fotos = mock(FotoDoPersonagemService.class);
        when(fotos.buscarDePersonagem(120L)).thenReturn(Optional.of(FOTO_DA_LYRA));
        when(fotos.buscarDePersonagem(500L)).thenReturn(Optional.of(FOTO_DO_GOBLIN));
        armazem = mock(ArmazemDeCombates.class);
        service = new FotoDoTokenService(new CombatesVisiveis(mesaService, new GerenciadorMesasAtivas(), armazem), fotos);

        combate = new Combate("c1", "Combate 1", MESTRE, Instant.parse("2026-12-07T12:00:00Z"));
        combate.adicionarJogador(ARIA, "Aria", "Lyra", 2, 0, 120L);
        combate.adicionarJogador(30L, "Brom", "Thorn", 1, 0);
        combate.adicionarMonstro(500L, "Goblin", "Goblin 1", "Mestre", 2, 0, false);
        combate.adicionarMonstro(500L, "Goblin", "Goblin 2", "Mestre", 2, 0, true);
        when(armazem.daMesa(MESA)).thenReturn(List.of(combate.retrato()));
    }

    @Test
    void deveMostrarAoMestreAFotoDeQualquerTokenInclusiveOculto() {
        assertEquals(Optional.of(FOTO_DA_LYRA), service.buscar(MESA, "c1", "20", MESTRE));
        assertEquals(Optional.of(FOTO_DO_GOBLIN), service.buscar(MESA, "c1", "monstro-2", MESTRE));
    }

    @Test
    void deveMostrarAoJogadorDoCombateSoOsTokensVisiveis() {
        assertEquals(Optional.of(FOTO_DO_GOBLIN), service.buscar(MESA, "c1", "monstro-1", ARIA));
        assertEquals(Optional.of(FOTO_DA_LYRA), service.buscar(MESA, "c1", "20", ARIA));

        RecursoNaoEncontradoException erro = assertThrows(RecursoNaoEncontradoException.class,
                () -> service.buscar(MESA, "c1", "monstro-2", ARIA));
        assertEquals("Token não encontrado.", erro.getMessage());
        verify(fotos, times(1)).buscarDePersonagem(500L);
    }

    @Test
    void deveNegarQuemNaoEstaNoCombateSemDizerSeEleExiste() {
        assertThrows(AccessDeniedException.class, () -> service.buscar(MESA, "c1", "20", CAEL));
        assertThrows(AccessDeniedException.class, () -> service.buscar(MESA, "outro", "20", CAEL));
        assertThrows(AccessDeniedException.class, () -> service.buscar(MESA, "outro", "20", ARIA));
        verifyNoInteractions(fotos);
    }

    @Test
    void deveResponderSemFotoQuandoOTokenNaoTemFicha() {
        assertTrue(service.buscar(MESA, "c1", "30", MESTRE).isEmpty());
    }

    @Test
    void deveDizerAoMestreQueOCombateNaoExiste() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar(MESA, "outro", "20", MESTRE));
    }

    @Test
    void deveMarcarADataDaFotoSoNasEntradasComFicha() {
        LocalDateTime atualizada = LocalDateTime.parse("2026-12-07T10:00:00");
        CombatesDaMesaDto visao = CombatesDaMesaDto.visaoDo(List.of(CombateDto.de(combate)), ARIA, false)
                .comFotos(Map.of(500L, atualizada));

        List<CombateDto.EntradaDto> entradas = visao.completos().get(0).participantes();
        assertEquals(3, entradas.size());
        assertNull(entradas.get(0).fotoAtualizadaEm());
        assertNull(entradas.get(1).fotoAtualizadaEm());
        assertEquals(atualizada, entradas.get(2).fotoAtualizadaEm());
        assertEquals(List.of(120L, 500L, 500L), CombateDto.de(combate).personagens().toList());
    }
}
