package com.arcana.backend.chat.combate;

import com.arcana.backend.character.model.NivelDeCarga;
import com.arcana.backend.chat.dice.ModoRolagem;
import com.arcana.backend.chat.dice.RolagemDadosService;
import com.arcana.backend.table.FichaDeParticipante;
import com.arcana.backend.table.service.MesaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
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

    @Test
    void deveRetomarComAVidaAtualDaFichaDoJogador() {
        when(mesaService.jogadoresDaMesa(MESA)).thenReturn(Set.of(20L));
        when(mesaService.buscarFichaDoJogadorNaMesa(MESA, 20L)).thenReturn(new FichaDeParticipante(20L, "Aria", 120L,
                "Lyra", Map.of(), Map.of(), Map.of(), 0, null, 4, 30));
        Combate combate = new Combate("a", "Combate a", MESTRE, Instant.parse("2026-12-04T12:00:00Z"));
        combate.adicionarJogador(20L, "Aria", "Lyra", 0, 0, 120L, new Combate.Vida(30, 30));

        List<Combate> retomados = combateService.combatesParaRetomar(MESA, List.of(combate.retrato()));

        assertEquals(new Combate.Vida(4, 30), retomados.get(0).entrada("20").getVida());
    }

    @Test
    void deveRetomarComACargaAtualDasFichasDoJogadorEDoMestre() {
        when(mesaService.jogadoresDaMesa(MESA)).thenReturn(Set.of(20L));
        when(mesaService.buscarFichaDoJogadorNaMesa(MESA, 20L)).thenReturn(new FichaDeParticipante(20L, "Aria", 120L,
                "Lyra", Map.of(), Map.of(), Map.of(), 0, null, 4, 30, NivelDeCarga.SOBRECARGA));
        when(mesaService.buscarFichaDeNpcDaMesa(MESA, 500L, MESTRE)).thenReturn(new FichaDeParticipante(MESTRE,
                "Mestre", 500L, "Ogro", Map.of(), Map.of(), Map.of(), 0, null, 50, 50, NivelDeCarga.SOBRECARGA_PESADA));
        Combate combate = new Combate("a", "Combate a", MESTRE, Instant.parse("2026-12-04T12:00:00Z"));
        combate.adicionarJogador(20L, "Aria", "Lyra", 0, 0, 120L, new Combate.Vida(30, 30));
        combate.adicionarMonstro(500L, "Ogro", "Ogro", "Mestre", 0, 0);

        Combate retomado = combateService.combatesParaRetomar(MESA, List.of(combate.retrato())).get(0);

        assertEquals(NivelDeCarga.SOBRECARGA, retomado.entrada("20").getCarga());
        assertEquals(NivelDeCarga.SOBRECARGA_PESADA, retomado.entrada("monstro-1").getCarga());
    }
}
