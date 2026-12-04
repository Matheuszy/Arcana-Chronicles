package com.arcana.backend.chat.combate;

import com.arcana.backend.chat.dice.ModoRolagem;
import com.arcana.backend.chat.dice.RolagemDadosService;
import com.arcana.backend.table.service.MesaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CombateRetomadaTest {

    private static final Long MESA = 1L;
    private static final Long MESTRE = 10L;

    private MesaService mesaService;
    private CombateService combateService;

    @BeforeEach
    void setUp() {
        mesaService = mock(MesaService.class);
        combateService = new CombateService(mesaService, new RolagemDadosService(), Clock.systemUTC());
    }

    private static Iniciativa total(int total) {
        return new Iniciativa(List.of(total), total, 0, 0, total, ModoRolagem.NORMAL);
    }

    private static RetratoDoCombate combateCom(String id, Long... jogadores) {
        Combate combate = new Combate(id, "Combate " + id, MESTRE, Instant.parse("2026-12-04T12:00:00Z"));
        for (Long jogador : jogadores) {
            combate.adicionarJogador(jogador, "Jogador " + jogador, "Personagem " + jogador, 0, 0);
        }
        for (int i = 0; i < jogadores.length; i++) {
            combate.registrarIniciativa(Combate.idDoJogador(jogadores[i]), total(20 - i));
        }
        return combate.retrato();
    }

    @Test
    void deveRetomarOsCombatesComOsJogadoresQueContinuamNaMesa() {
        when(mesaService.jogadoresDaMesa(MESA)).thenReturn(Set.of(20L, 30L));

        List<Combate> retomados = combateService.combatesParaRetomar(MESA, List.of(combateCom("a", 20L, 30L)));

        assertEquals(1, retomados.size());
        assertEquals("20", retomados.get(0).idDoTurno());
        assertEquals(2, retomados.get(0).entradasEmOrdem().size());
    }

    @Test
    void deveTirarDaRetomadaQuemNaoEhMaisJogadorDaMesa() {
        when(mesaService.jogadoresDaMesa(MESA)).thenReturn(Set.of(30L));

        List<Combate> retomados = combateService.combatesParaRetomar(MESA, List.of(combateCom("a", 20L, 30L)));

        assertEquals(List.of("30"), retomados.get(0).entradasEmOrdem().stream().map(Combate.Entrada::getId).toList());
        assertEquals("30", retomados.get(0).idDoTurno());
    }

    @Test
    void deveDescartarOCombateQueFicouSemJogadoresNaMesa() {
        when(mesaService.jogadoresDaMesa(MESA)).thenReturn(Set.of(30L));

        List<Combate> retomados = combateService.combatesParaRetomar(MESA,
                List.of(combateCom("a", 20L), combateCom("b", 30L)));

        assertEquals(List.of("b"), retomados.stream().map(Combate::getId).toList());
    }

    @Test
    void naoDeveConsultarAMesaQuandoNaoHaCombateSalvo() {
        assertTrue(combateService.combatesParaRetomar(MESA, List.of()).isEmpty());
        verifyNoInteractions(mesaService);
    }
}
