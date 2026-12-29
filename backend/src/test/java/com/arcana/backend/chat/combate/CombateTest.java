package com.arcana.backend.chat.combate;

import com.arcana.backend.character.model.NivelDeCarga;
import com.arcana.backend.chat.dice.ModoRolagem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class CombateTest {

    private static final Long MESTRE = 1L;

    private Combate combate;

    @BeforeEach
    void setUp() {
        combate = new Combate("c1", "Combate 1", MESTRE, Instant.parse("2026-10-30T12:00:00Z"));
        combate.adicionarJogador(20L, "Aria", "Lyra", 2, 2);
        combate.adicionarJogador(30L, "Brom", "Thorn", 3, 2);
        combate.adicionarJogador(40L, "Cael", "Mira", 1, 2);
    }

    private static Iniciativa total(int total) {
        return new Iniciativa(List.of(total), total, 0, 0, total, ModoRolagem.NORMAL);
    }

    private void todosRolam(int aria, int brom, int cael) {
        combate.registrarIniciativa("20", total(aria));
        combate.registrarIniciativa("30", total(brom));
        combate.registrarIniciativa("40", total(cael));
    }

    private List<String> ordem() {
        return combate.entradasEmOrdem().stream().map(Combate.Entrada::getId).toList();
    }

    @Test
    void deveOrdenarPeloMaiorTotalSoQuandoTodosRolarem() {
        combate.registrarIniciativa("20", total(10));
        combate.registrarIniciativa("30", total(18));

        assertEquals(Combate.Fase.INICIATIVA, combate.getFase());
        assertNull(combate.idDoTurno());

        combate.registrarIniciativa("40", total(14));

        assertEquals(Combate.Fase.EM_ANDAMENTO, combate.getFase());
        assertEquals(List.of("30", "40", "20"), ordem());
        assertEquals("30", combate.idDoTurno());
    }

    @Test
    void deveDesempatarPelaDestrezaMaior() {
        todosRolam(15, 15, 15);

        assertEquals(List.of("30", "20", "40"), ordem());
    }

    @Test
    void deveManterOTurnoDeQuemEstaNaVezAoReordenarPorRerolagem() {
        todosRolam(10, 18, 14);
        combate.passarTurno();
        assertEquals("40", combate.idDoTurno());

        combate.liberarRerolagem(List.of("20"));
        combate.registrarIniciativa("20", total(30));

        assertEquals(List.of("20", "30", "40"), ordem());
        assertEquals("40", combate.idDoTurno());
    }

    @Test
    void deveVoltarAoPrimeiroEAvancarARodadaAoPassarOUltimoTurno() {
        todosRolam(10, 18, 14);

        combate.passarTurno();
        combate.passarTurno();
        assertEquals(1, combate.getRodada());

        combate.passarTurno();

        assertEquals("30", combate.idDoTurno());
        assertEquals(2, combate.getRodada());
    }

    @Test
    void deveRecusarPassarTurnoAntesDaIniciativaCompleta() {
        combate.registrarIniciativa("20", total(10));

        assertThrows(IllegalStateException.class, () -> combate.passarTurno());
    }

    @Test
    void deveRecusarLiberarRerolagemDeQuemNaoParticipa() {
        todosRolam(10, 18, 14);

        assertThrows(IllegalStateException.class, () -> combate.liberarRerolagem(List.of("99")));
    }

    @Test
    void deveIniciarOCombateQuandoOUltimoPendenteSaiDaMesa() {
        combate.registrarIniciativa("20", total(10));
        combate.registrarIniciativa("30", total(18));

        combate.removerJogador(40L);

        assertEquals(Combate.Fase.EM_ANDAMENTO, combate.getFase());
        assertEquals(List.of("30", "20"), ordem());
    }

    @Test
    void devePassarOTurnoAoProximoQuandoQuemEstavaNaVezSai() {
        todosRolam(10, 18, 14);

        combate.removerJogador(30L);

        assertEquals("40", combate.idDoTurno());
        assertEquals(1, combate.getRodada());
    }

    @Test
    void deveContarNovaRodadaQuandoOUltimoDaOrdemSaiNaPropriaVez() {
        todosRolam(10, 18, 14);
        combate.passarTurno();
        combate.passarTurno();

        combate.removerJogador(20L);

        assertEquals("30", combate.idDoTurno());
        assertEquals(2, combate.getRodada());
    }

    @Test
    void deveManterOTurnoQuandoSaiAlguemQueJaTinhaJogado() {
        todosRolam(10, 18, 14);
        combate.passarTurno();

        combate.removerJogador(30L);

        assertEquals("40", combate.idDoTurno());
    }

    @Test
    void devePermitirRolagemLivreSoParaQuemEstaNoTurno() {
        assertFalse(combate.podeRolarLivremente(30L));

        todosRolam(10, 18, 14);

        assertTrue(combate.podeRolarLivremente(30L));
        assertFalse(combate.podeRolarLivremente(20L));
    }

    @Test
    void deveEsperarOsMonstrosRolaremParaFecharAOrdem() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin 1", "Gandalf", 2, 2);
        combate.adicionarMonstro(500L, "Goblin", "Goblin 2", "Gandalf", 2, 2);
        todosRolam(10, 18, 14);

        assertEquals(Combate.Fase.INICIATIVA, combate.getFase());

        combate.registrarIniciativa("monstro-1", total(16));
        combate.registrarIniciativa("monstro-2", total(12));

        assertEquals(List.of("30", "monstro-1", "40", "monstro-2", "20"), ordem());
    }

    @Test
    void deveEntregarOTurnoDoMonstroAoMestre() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Gandalf", 2, 2);
        todosRolam(10, 18, 14);
        combate.registrarIniciativa("monstro-1", total(30));

        assertEquals("monstro-1", combate.idDoTurno());
        assertEquals(MESTRE, combate.controladorDoTurno());
        assertTrue(combate.podeRolarLivremente(MESTRE));
        assertFalse(combate.podeRolarLivremente(30L));
    }

    @Test
    void deveDarUmaEntradaPorMonstroSemCopiarAFicha() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin 1", "Gandalf", 2, 2);
        combate.adicionarMonstro(500L, "Goblin", "Goblin 2", "Gandalf", 2, 2);

        Combate.Entrada primeiro = combate.entrada("monstro-1");
        Combate.Entrada segundo = combate.entrada("monstro-2");

        assertEquals(500L, primeiro.getPersonagemId());
        assertEquals(500L, segundo.getPersonagemId());
        assertEquals("Goblin", primeiro.getGrupo());
        assertEquals(Combate.TipoEntrada.MONSTRO, primeiro.getTipo());
        assertNotEquals(primeiro.getId(), segundo.getId());
    }

    @Test
    void deveEncerrarOCombateQuandoSoSobramMonstros() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Gandalf", 2, 2);
        CombateDaMesa daMesa = new CombateDaMesa();
        daMesa.iniciar(combate);

        daMesa.removerJogador(20L);
        daMesa.removerJogador(30L);
        assertEquals(1, daMesa.estados().size());

        daMesa.removerJogador(40L);

        assertTrue(daMesa.estados().isEmpty());
    }

    @Test
    void deveDeixarQuemEntraNaFaseDeIniciativaRolarNaHora() {
        combate.adicionarJogador(50L, "Dax", "Kael", 0, 0);

        Combate.Entrada dax = combate.entrada("50");
        assertFalse(dax.isAguardandoFimDoTurno());
        assertDoesNotThrow(() -> combate.registrarIniciativa("50", total(12)));
    }

    @Test
    void deveSegurarARolagemDeQuemEntraNoCombateEmAndamentoAteOFimDoTurnoAtual() {
        todosRolam(20, 15, 10);
        combate.adicionarJogador(50L, "Dax", "Kael", 0, 0);

        assertTrue(combate.entrada("50").isAguardandoFimDoTurno());
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> combate.registrarIniciativa("50", total(12)));
        assertEquals("Aguarde o fim do turno atual para rolar a iniciativa.", erro.getMessage());

        combate.passarTurno();

        assertFalse(combate.entrada("50").isAguardandoFimDoTurno());
        assertDoesNotThrow(() -> combate.registrarIniciativa("50", total(12)));
    }

    @Test
    void deveManterOCombateAndandoEnquantoQuemEntrouNaoRola() {
        todosRolam(20, 15, 10);
        combate.adicionarJogador(50L, "Dax", "Kael", 0, 0);

        combate.passarTurno();
        combate.passarTurno();
        combate.passarTurno();

        assertEquals(Combate.Fase.EM_ANDAMENTO, combate.getFase());
        assertEquals(2, combate.getRodada());
        assertEquals("20", combate.idDoTurno());
        assertEquals(List.of("20", "30", "40", "50"), ordem());
    }

    @Test
    void deveAgirNestaRodadaQuandoAPosicaoDeQuemEntrouAindaNaoPassou() {
        todosRolam(20, 15, 10);
        combate.adicionarJogador(50L, "Dax", "Kael", 0, 0);
        combate.passarTurno();

        combate.registrarIniciativa("50", total(12));

        assertEquals(List.of("20", "30", "50", "40"), ordem());
        assertEquals("30", combate.idDoTurno());
        combate.passarTurno();
        assertEquals("50", combate.idDoTurno());
        assertEquals(1, combate.getRodada());
    }

    @Test
    void deveAgirSoNaProximaRodadaQuandoAPosicaoDeQuemEntrouJaPassou() {
        todosRolam(20, 15, 10);
        combate.adicionarJogador(50L, "Dax", "Kael", 0, 0);
        combate.passarTurno();

        combate.registrarIniciativa("50", total(18));

        assertEquals(List.of("20", "50", "30", "40"), ordem());
        assertEquals("30", combate.idDoTurno());
        combate.passarTurno();
        assertEquals("40", combate.idDoTurno());
        combate.passarTurno();
        assertEquals("20", combate.idDoTurno());
        assertEquals(2, combate.getRodada());
        combate.passarTurno();
        assertEquals("50", combate.idDoTurno());
    }

    @Test
    void deveRecusarJogadorQueJaEstaNoCombate() {
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> combate.adicionarJogador(20L, "Aria", "Lyra", 2, 0));

        assertEquals("Lyra já está neste combate.", erro.getMessage());
    }

    @Test
    void deveRemoverQuemEntrouSemRolarSemMexerNoTurno() {
        todosRolam(20, 15, 10);
        combate.passarTurno();
        combate.adicionarJogador(50L, "Dax", "Kael", 0, 0);

        combate.removerJogador(50L);

        assertEquals("30", combate.idDoTurno());
        assertEquals(List.of("20", "30", "40"), ordem());
    }

    @Test
    void deveRestaurarOCombateIgualAoRetratoComTurnoReacoesEOcultos() {
        todosRolam(20, 15, 10);
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 1, true);
        combate.passarTurno();
        combate.declararReacao("20", new Combate.Reacao(Combate.TipoReacao.OUTRA, "Escudo"));
        combate.liberarRerolagem(List.of("40"));

        Combate restaurado = Combate.restaurar(combate.retrato());

        assertEquals(combate.retrato(), restaurado.retrato());
        assertEquals(CombateDto.de(combate), CombateDto.de(restaurado));
        assertEquals("30", restaurado.idDoTurno());
        assertTrue(restaurado.entrada("monstro-1").isOculto());
        assertEquals("Escudo", restaurado.entrada("20").getReacaoAberta().rotulo());
    }

    @Test
    void deveContinuarOCombateRestauradoDoMesmoJeitoQueOOriginal() {
        todosRolam(20, 15, 10);
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 1, false);
        Combate restaurado = Combate.restaurar(combate.retrato());

        for (Combate alvo : List.of(combate, restaurado)) {
            alvo.passarTurno();
            alvo.passarTurno();
            alvo.passarTurno();
            alvo.adicionarMonstro(500L, "Goblin", "Goblin 2", "Mestre", 2, 1, false);
        }

        assertEquals(CombateDto.de(combate), CombateDto.de(restaurado));
        assertEquals(2, restaurado.getRodada());
        assertEquals("monstro-2", restaurado.entradasEmOrdem().get(4).getId());
    }

    @Test
    void deveRestaurarCombateAindaRolandoIniciativaSemTurno() {
        combate.registrarIniciativa("20", total(12));

        Combate restaurado = Combate.restaurar(combate.retrato());

        assertEquals(Combate.Fase.INICIATIVA, restaurado.getFase());
        assertNull(restaurado.idDoTurno());
        assertEquals(12, restaurado.entrada("20").getIniciativa().total());
        assertTrue(restaurado.entrada("30").aguardandoRolagem());
    }

    private Combate.Posicao posicao(String entradaId) {
        return combate.entrada(entradaId).getPosicao();
    }

    private void mestreMove(String entradaId, int x, int y) {
        combate.moverToken(entradaId, x, y, MESTRE, true);
    }

    @Test
    void deveColocarJogadoresAEsquerdaEMonstrosADireitaSemSobrepor() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 1, false);

        assertEquals(new Combate.Posicao(0, 0), posicao("20"));
        assertEquals(new Combate.Posicao(0, 1), posicao("30"));
        assertEquals(new Combate.Posicao(0, 2), posicao("40"));
        assertEquals(new Combate.Posicao(19, 0), posicao("monstro-1"));
    }

    @Test
    void deveDeixarOJogadorMoverSoOProprioTokenNoProprioTurno() {
        todosRolam(20, 15, 10);

        IllegalStateException foraDoTurno = assertThrows(IllegalStateException.class,
                () -> combate.moverToken("30", 5, 5, 30L, false));
        IllegalStateException alheio = assertThrows(IllegalStateException.class,
                () -> combate.moverToken("30", 5, 5, 20L, false));
        combate.moverToken("20", 5, 5, 20L, false);

        assertEquals("Você só pode mover o seu token no seu turno.", foraDoTurno.getMessage());
        assertEquals("Você só pode mover o seu próprio token.", alheio.getMessage());
        assertEquals(new Combate.Posicao(5, 5), posicao("20"));
    }

    @Test
    void deveRecusarMovimentoDoJogadorAntesDeTodosRolaremAIniciativa() {
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> combate.moverToken("20", 5, 5, 20L, false));

        assertEquals("Aguarde todos rolarem a iniciativa para mover o seu token.", erro.getMessage());
    }

    @Test
    void deveDeixarOMestreMoverQualquerTokenAQualquerMomento() {
        mestreMove("30", 7, 3);
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 1, true);
        mestreMove("monstro-1", 8, 3);

        assertEquals(new Combate.Posicao(7, 3), posicao("30"));
        assertEquals(new Combate.Posicao(8, 3), posicao("monstro-1"));
    }

    @Test
    void deveManterOTokenInteiroDentroDaArena() {
        mestreMove("20", 19, 14);
        combate.mudarTamanho("30", Combate.Tamanho.GRANDE);

        assertThrows(IllegalArgumentException.class, () -> mestreMove("40", 20, 0));
        assertThrows(IllegalArgumentException.class, () -> mestreMove("40", -1, 0));
        IllegalArgumentException grande = assertThrows(IllegalArgumentException.class, () -> mestreMove("30", 19, 0));
        assertEquals("O token precisa ficar dentro da Arena.", grande.getMessage());
    }

    @Test
    void deveRecusarEspacoOcupadoContandoAAreaDosTokensGrandes() {
        mestreMove("20", 10, 10);
        combate.mudarTamanho("20", Combate.Tamanho.ENORME);

        IllegalStateException erro = assertThrows(IllegalStateException.class, () -> mestreMove("30", 12, 12));
        mestreMove("30", 13, 12);

        assertEquals("Esse espaço já está ocupado.", erro.getMessage());
        assertEquals(new Combate.Posicao(13, 12), posicao("30"));
    }

    @Test
    void naoDeveDeixarOTokenOcultoDenunciarSuaPosicaoAoJogador() {
        todosRolam(20, 15, 10);
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 1, true);
        mestreMove("monstro-1", 3, 3);

        combate.moverToken("20", 3, 3, 20L, false);
        assertThrows(IllegalStateException.class, () -> mestreMove("30", 3, 3));
        combate.revelar(List.of("monstro-1"));

        assertEquals(new Combate.Posicao(3, 3), posicao("20"));
        assertNotEquals(new Combate.Posicao(3, 3), posicao("monstro-1"));
        assertEquals(1, Math.max(Math.abs(posicao("monstro-1").x() - 3), Math.abs(posicao("monstro-1").y() - 3)));
    }

    @Test
    void deveLevarParaOEspacoLivreMaisProximoQuandoAArenaDiminui() {
        mestreMove("20", 18, 12);
        mestreMove("30", 9, 9);

        combate.configurarArena(10, 10, 3);

        assertEquals(new Combate.Posicao(8, 8), posicao("20"));
        assertEquals(new Combate.Posicao(9, 9), posicao("30"));
        assertEquals(10, combate.getLarguraDaArena());
        assertEquals(3, combate.getMetrosPorQuadrado());
    }

    @Test
    void deveRecusarArenaForaDosLimitesDeTamanho() {
        assertThrows(IllegalArgumentException.class, () -> combate.configurarArena(4, 10, 1.5));
        assertThrows(IllegalArgumentException.class, () -> combate.configurarArena(10, 51, 1.5));
        assertThrows(IllegalArgumentException.class, () -> combate.configurarArena(10, 10, 0));
    }

    @Test
    void deveDesfazerAConfiguracaoQuandoOsTokensNaoCabemNaArenaMenor() {
        combate.mudarTamanho("20", Combate.Tamanho.IMENSO);
        combate.mudarTamanho("30", Combate.Tamanho.IMENSO);
        Combate.Posicao antes20 = posicao("20");
        Combate.Posicao antes30 = posicao("30");

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> combate.configurarArena(5, 5, 1.5));

        assertEquals("A Arena ficaria pequena demais para todos os tokens.", erro.getMessage());
        assertEquals(20, combate.getLarguraDaArena());
        assertEquals(15, combate.getAlturaDaArena());
        assertEquals(antes20, posicao("20"));
        assertEquals(antes30, posicao("30"));
    }

    @Test
    void deveAfastarOTokenQueCresceuSemEspacoNoLugarAtual() {
        combate.mudarTamanho("30", Combate.Tamanho.GRANDE);

        Combate.Posicao novo = posicao("30");
        assertEquals(Combate.Tamanho.GRANDE, combate.entrada("30").getTamanho());
        for (String outro : List.of("20", "40")) {
            Combate.Posicao alheia = posicao(outro);
            boolean sobrepoe = alheia.x() >= novo.x() && alheia.x() < novo.x() + 2
                    && alheia.y() >= novo.y() && alheia.y() < novo.y() + 2;
            assertFalse(sobrepoe, outro);
        }
    }

    @Test
    void deveRestaurarPosicoesTamanhosEAArena() {
        combate.configurarArena(30, 20, 3);
        mestreMove("20", 12, 7);
        combate.mudarTamanho("30", Combate.Tamanho.GRANDE);

        Combate restaurado = Combate.restaurar(combate.retrato());

        assertEquals(CombateDto.de(combate), CombateDto.de(restaurado));
        assertEquals(new Combate.Posicao(12, 7), restaurado.entrada("20").getPosicao());
        assertEquals(Combate.Tamanho.GRANDE, restaurado.entrada("30").getTamanho());
        assertEquals(30, restaurado.getLarguraDaArena());
    }

    @Test
    void deveMarcarQualquerQuadradoDaArenaInclusiveOcupado() {
        assertEquals(new MarcadorDaArena("c1", 0, 0, "Lyra"), combate.marcar(0, 0, "Lyra"));
        assertEquals(new MarcadorDaArena("c1", 19, 14, "Mestre"), combate.marcar(19, 14, "Mestre"));
    }

    @Test
    void deveRecusarMarcadorForaDaArena() {
        for (int[] fora : new int[][]{{-1, 0}, {0, -1}, {20, 0}, {0, 15}}) {
            IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                    () -> combate.marcar(fora[0], fora[1], "Lyra"));
            assertEquals("O marcador precisa ficar dentro da Arena.", erro.getMessage());
        }
    }

    @Test
    void deveListarSoOsJogadoresDoCombate() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 1, false);

        assertEquals(Set.of(20L, 30L, 40L), combate.jogadores());
    }

    private static final Instant FUNDO_ENVIADO = Instant.parse("2026-12-07T15:00:00Z");

    private void comFundo() {
        combate.definirFundo(2000, 1500, FUNDO_ENVIADO);
    }

    @Test
    void deveCalcularAGradePelaImagemMantendoAsColunasAoReceberOFundo() {
        combate.configurarArena(20, 15, 1.5);
        mestreMove("20", 4, 6);

        comFundo();

        Combate.Fundo fundo = combate.getFundo();
        assertEquals(new Combate.Fundo(2000, 1500, FUNDO_ENVIADO, 100, 0, 0, true), fundo);
        assertEquals(20, combate.getLarguraDaArena());
        assertEquals(15, combate.getAlturaDaArena());
        assertEquals(new Combate.Posicao(4, 6), posicao("20"));
    }

    @Test
    void deveManterOTokenNoMesmoPontoDoMapaAoAproximarAGrade() {
        comFundo();
        mestreMove("20", 4, 6);

        combate.calibrarGrade(40, 0, 0, true, 1.5);

        assertEquals(50, combate.getLarguraDaArena());
        assertEquals(37, combate.getAlturaDaArena());
        assertEquals(new Combate.Posicao(11, 16), posicao("20"));
    }

    @Test
    void deveManterOTokenNoMesmoPontoDoMapaAoAfastarAGrade() {
        comFundo();
        mestreMove("20", 4, 6);

        combate.calibrarGrade(200, 0, 0, false, 3);

        assertEquals(10, combate.getLarguraDaArena());
        assertEquals(7, combate.getAlturaDaArena());
        assertEquals(new Combate.Posicao(2, 3), posicao("20"));
        assertFalse(combate.getFundo().linhasVisiveis());
        assertEquals(3, combate.getMetrosPorQuadrado());
    }

    @Test
    void deveConsiderarODeslocamentoDaGradeNoPontoDoMapa() {
        comFundo();
        mestreMove("20", 4, 6);

        combate.calibrarGrade(100, 30, 0, true, 1.5);

        assertEquals(19, combate.getLarguraDaArena());
        assertEquals(new Combate.Posicao(4, 6), posicao("20"));
        assertEquals(30, combate.getFundo().deslocamentoXPx());
    }

    @Test
    void deveLevarParaOQuadradoLivreMaisProximoQuemCaiNoMesmoLugarSemSairDaGrade() {
        comFundo();

        combate.calibrarGrade(400, 0, 0, true, 1.5);

        assertEquals(5, combate.getLarguraDaArena());
        assertEquals(5, combate.getAlturaDaArena());
        assertEquals(new Combate.Posicao(0, 0), posicao("20"));
        assertEquals(new Combate.Posicao(1, 0), posicao("30"));
        assertEquals(new Combate.Posicao(0, 1), posicao("40"));
    }

    @Test
    void deveDesfazerACalibracaoQuandoOsTokensNaoCabemNaGrade() {
        for (int i = 0; i < 23; i++) {
            combate.adicionarMonstro(500L, "Goblin", "Goblin " + i, "Mestre", 0, 0, false);
        }
        comFundo();
        Combate.Posicao antes = posicao("monstro-7");

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> combate.calibrarGrade(400, 0, 0, true, 1.5));

        assertEquals("A grade ficaria pequena demais para todos os tokens.", erro.getMessage());
        assertEquals(100, combate.getFundo().quadradoPx());
        assertEquals(20, combate.getLarguraDaArena());
        assertEquals(antes, posicao("monstro-7"));
    }

    @Test
    void deveRecusarCalibracaoInvalidaOuSemFundo() {
        assertEquals("Envie uma imagem de fundo antes de calibrar a grade.", assertThrows(IllegalStateException.class,
                () -> combate.calibrarGrade(100, 0, 0, true, 1.5)).getMessage());
        comFundo();
        assertThrows(IllegalArgumentException.class, () -> combate.calibrarGrade(9, 0, 0, true, 1.5));
        assertThrows(IllegalArgumentException.class, () -> combate.calibrarGrade(401, 0, 0, true, 1.5));
        assertThrows(IllegalArgumentException.class, () -> combate.calibrarGrade(100, 100, 0, true, 1.5));
        assertThrows(IllegalArgumentException.class, () -> combate.calibrarGrade(100, 0, -1, true, 1.5));
        assertThrows(IllegalArgumentException.class, () -> combate.calibrarGrade(100, 0, 0, true, 11));
        assertEquals("Com imagem de fundo, o tamanho da Arena vem da calibração da grade.",
                assertThrows(IllegalStateException.class, () -> combate.configurarArena(30, 30, 1.5)).getMessage());
    }

    @Test
    void deveTirarOFundoMantendoAGradeEOsTokens() {
        comFundo();
        combate.calibrarGrade(50, 0, 0, true, 1.5);
        mestreMove("20", 30, 20);

        combate.removerFundo();

        assertNull(combate.getFundo());
        assertEquals(40, combate.getLarguraDaArena());
        assertEquals(30, combate.getAlturaDaArena());
        assertEquals(new Combate.Posicao(30, 20), posicao("20"));
        assertThrows(IllegalStateException.class, combate::removerFundo);
    }

    @Test
    void deveRestaurarOFundoEACalibracao() {
        comFundo();
        combate.calibrarGrade(80, 12, 5, false, 1.5);

        Combate restaurado = Combate.restaurar(combate.retrato());

        assertEquals(combate.getFundo(), restaurado.getFundo());
        assertEquals(CombateDto.de(combate), CombateDto.de(restaurado));
    }

    @Test
    void deveComecarOMonstroComAVidaCheiaDaFichaEAjustarSemPassarDosLimites() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin 1", "Mestre", 2, 0, false, Combate.Categoria.MONSTRO,
                Combate.Vida.cheia(7));

        assertEquals(new Combate.Vida(7, 7), combate.entrada("monstro-1").getVida());
        assertFalse(combate.entrada("monstro-1").isVidaVisivel());

        combate.ajustarVida("monstro-1", 3);
        assertEquals(new Combate.Vida(3, 7), combate.entrada("monstro-1").getVida());

        combate.ajustarVida("monstro-1", -5);
        assertEquals(new Combate.Vida(0, 7), combate.entrada("monstro-1").getVida());

        combate.ajustarVida("monstro-1", 40);
        assertEquals(new Combate.Vida(7, 7), combate.entrada("monstro-1").getVida());
    }

    @Test
    void deveDarVidaPropriaACadaMonstroDaMesmaFicha() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin 1", "Mestre", 2, 0, false, Combate.Categoria.MONSTRO,
                Combate.Vida.cheia(7));
        combate.adicionarMonstro(500L, "Goblin", "Goblin 2", "Mestre", 2, 0, false, Combate.Categoria.MONSTRO,
                Combate.Vida.cheia(7));

        combate.ajustarVida("monstro-1", 2);

        assertEquals(2, combate.entrada("monstro-1").getVida().atual());
        assertEquals(7, combate.entrada("monstro-2").getVida().atual());
    }

    @Test
    void deveRecusarAjustarOuMostrarNaArenaAVidaDeUmJogador() {
        IllegalStateException erro = assertThrows(IllegalStateException.class, () -> combate.ajustarVida("20", 5));
        assertEquals("A vida de Lyra vem da ficha do jogador.", erro.getMessage());
        assertThrows(IllegalStateException.class, () -> combate.mostrarVida("20", true));
    }

    @Test
    void deveRecusarAjustarAVidaDeMonstroSemVidaMaximaNaFicha() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin 1", "Mestre", 2, 0);

        assertThrows(IllegalStateException.class, () -> combate.ajustarVida("monstro-1", 3));
    }

    @Test
    void deveAtualizarAVidaSoDoJogadorDaquelaFicha() {
        Combate outro = new Combate("c2", "Combate 2", MESTRE, Instant.parse("2026-10-30T12:00:00Z"));
        outro.adicionarJogador(20L, "Aria", "Lyra", 2, 2, 120L, new Combate.Vida(20, 20));
        outro.adicionarJogador(30L, "Brom", "Thorn", 3, 2, 130L, new Combate.Vida(15, 18));
        outro.adicionarMonstro(120L, "Lyra", "Sombra de Lyra", "Mestre", 2, 0, false, Combate.Categoria.MONSTRO,
                Combate.Vida.cheia(20));

        assertTrue(outro.atualizarVidaDaFicha(120L, new Combate.Vida(8, 20)));
        assertFalse(outro.atualizarVidaDaFicha(120L, new Combate.Vida(8, 20)));

        assertEquals(new Combate.Vida(8, 20), outro.entrada("20").getVida());
        assertEquals(new Combate.Vida(15, 18), outro.entrada("30").getVida());
        assertEquals(new Combate.Vida(20, 20), outro.entrada("monstro-1").getVida());
    }

    @Test
    void deveLevarAVidaDaFichaParaOMonstroQuandoAFichaTemUmSoToken() {
        combate.adicionarMonstro(500L, "Ogro", "Ogro", "Mestre", 0, 0, false, Combate.Categoria.CHEFE,
                Combate.Vida.cheia(60));

        assertTrue(combate.atualizarVidaDaFicha(500L, new Combate.Vida(42, 60)));

        assertEquals(new Combate.Vida(42, 60), combate.entrada("monstro-1").getVida());
    }

    @Test
    void deveManterAVidaDeCadaTokenQuandoAFichaTemVariosEAcompanharSoAVidaMaxima() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin 1", "Mestre", 2, 0, false, Combate.Categoria.MONSTRO,
                Combate.Vida.cheia(7));
        combate.adicionarMonstro(500L, "Goblin", "Goblin 2", "Mestre", 2, 0, false, Combate.Categoria.MONSTRO,
                Combate.Vida.cheia(7));
        combate.ajustarVida("monstro-1", 2);

        assertFalse(combate.atualizarVidaDaFicha(500L, new Combate.Vida(3, 7)));
        assertEquals(new Combate.Vida(2, 7), combate.entrada("monstro-1").getVida());
        assertEquals(new Combate.Vida(7, 7), combate.entrada("monstro-2").getVida());

        assertTrue(combate.atualizarVidaDaFicha(500L, new Combate.Vida(5, 5)));
        assertEquals(new Combate.Vida(2, 5), combate.entrada("monstro-1").getVida());
        assertEquals(new Combate.Vida(5, 5), combate.entrada("monstro-2").getVida());
    }

    @Test
    void deveTirarDoCombateOMonstroDaVezEPassarOTurnoAoProximoComAReacaoDeVolta() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 0);
        todosRolam(10, 18, 14);
        combate.registrarIniciativa("monstro-1", total(16));
        combate.passarTurno();
        combate.declararReacao("40", new Combate.Reacao(Combate.TipoReacao.OUTRA, "Escudo"));

        combate.removerDoCombate("monstro-1");

        assertEquals(List.of("30", "40", "20"), ordem());
        assertEquals("40", combate.idDoTurno());
        assertEquals(1, combate.getRodada());
        assertFalse(combate.entrada("40").isReacaoUsada());
        assertNull(combate.entrada("40").getReacaoAberta());
    }

    @Test
    void deveManterOTurnoAoTirarUmMonstroQueJaJogou() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 0);
        todosRolam(10, 18, 14);
        combate.registrarIniciativa("monstro-1", total(16));
        combate.passarTurno();
        combate.passarTurno();

        combate.removerDoCombate("monstro-1");

        assertEquals("40", combate.idDoTurno());
        assertEquals(List.of("30", "40", "20"), ordem());
    }

    @Test
    void deveComecarOCombateAoTirarOUltimoMonstroQueFaltavaRolar() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 0);
        todosRolam(10, 18, 14);
        assertEquals(Combate.Fase.INICIATIVA, combate.getFase());

        combate.removerDoCombate("monstro-1");

        assertEquals(Combate.Fase.EM_ANDAMENTO, combate.getFase());
        assertEquals("30", combate.idDoTurno());
    }

    @Test
    void deveRecusarQueOMestreTireUmJogadorDoCombate() {
        IllegalStateException erro = assertThrows(IllegalStateException.class, () -> combate.removerDoCombate("20"));

        assertEquals("O mestre só tira do combate os monstros, NPCs e chefes.", erro.getMessage());
        assertTrue(combate.temJogador(20L));
    }

    @Test
    void deveMostrarABarraEmPassosDeCincoPorCentoSemZerarQuemAindaTemVida() {
        assertEquals(100, new Combate.Vida(30, 30).percentual());
        assertEquals(50, new Combate.Vida(15, 30).percentual());
        assertEquals(5, new Combate.Vida(1, 30).percentual());
        assertEquals(0, new Combate.Vida(0, 30).percentual());
        assertEquals(100, new Combate.Vida(35, 30).percentual());
        assertNull(Combate.Vida.daFicha(5, 0));
    }

    @Test
    void deveGuardarAVidaEAVisibilidadeNoRetratoDoCombate() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin 1", "Mestre", 2, 0, false, Combate.Categoria.MONSTRO,
                Combate.Vida.cheia(7));
        combate.ajustarVida("monstro-1", 4);
        combate.mostrarVida("monstro-1", true);

        Combate restaurado = Combate.restaurar(combate.retrato());

        assertEquals(new Combate.Vida(4, 7), restaurado.entrada("monstro-1").getVida());
        assertTrue(restaurado.entrada("monstro-1").isVidaVisivel());
    }

    private BitSet celulas(int... coordenadas) {
        BitSet celulas = new BitSet();
        for (int i = 0; i < coordenadas.length; i += 2) {
            celulas.set(coordenadas[i + 1] * combate.getLarguraDaArena() + coordenadas[i]);
        }
        return celulas;
    }

    private Combate.Entrada goblinEm(int x, int y) {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 0);
        Combate.Entrada goblin = combate.entrada("monstro-1");
        combate.moverToken(goblin.getId(), x, y, MESTRE, true);
        return goblin;
    }

    @Test
    void deveEsconderDosJogadoresOMonstroCobertoPelaSombraMasNaoOsJogadores() {
        Combate.Entrada goblin = goblinEm(10, 5);
        mestreMove("20", 11, 5);

        combate.aplicarEfeitos(celulas(10, 5, 11, 5), null);

        assertTrue(combate.escondidaDosJogadores(goblin));
        assertTrue(combate.cobertaPelaSombra(combate.entrada("20")));
        assertFalse(combate.escondidaDosJogadores(combate.entrada("20")));
    }

    @Test
    void deveMostrarOMonstroGrandeQueAindaTemUmaParteForaDaSombra() {
        Combate.Entrada goblin = goblinEm(10, 5);
        combate.mudarTamanho(goblin.getId(), Combate.Tamanho.GRANDE);

        combate.aplicarEfeitos(celulas(10, 5, 11, 5, 10, 6), null);
        assertFalse(combate.escondidaDosJogadores(goblin));

        combate.aplicarEfeitos(celulas(10, 5, 11, 5, 10, 6, 11, 6), null);
        assertTrue(combate.escondidaDosJogadores(goblin));
    }

    @Test
    void deveDeixarOJogadorAndarSobreOMonstroEscondidoNaSombraEAfastarOMonstroAoRevelar() {
        Combate.Entrada goblin = goblinEm(10, 5);
        combate.aplicarEfeitos(celulas(10, 5), null);
        todosRolam(18, 10, 5);
        combate.registrarIniciativa(goblin.getId(), total(1));

        combate.moverToken("20", 10, 5, 20L, false);
        assertEquals(new Combate.Posicao(10, 5), posicao("20"));

        combate.aplicarEfeitos(new BitSet(), null);

        assertEquals(new Combate.Posicao(10, 5), posicao("20"));
        assertNotEquals(new Combate.Posicao(10, 5), goblin.getPosicao());
        assertFalse(combate.escondidaDosJogadores(goblin));
    }

    @Test
    void deveRecusarAreaPintadaForaDaArena() {
        BitSet fora = new BitSet();
        fora.set(20 * 15);

        assertThrows(IllegalArgumentException.class, () -> combate.aplicarEfeitos(fora, null));
    }

    @Test
    void deveManterANevoaQuandoSoASombraMuda() {
        combate.aplicarEfeitos(celulas(1, 1), celulas(2, 2));

        combate.aplicarEfeitos(celulas(3, 3), null);

        assertEquals(celulas(3, 3), combate.getSombra());
        assertEquals(celulas(2, 2), combate.getNevoa());
    }

    @Test
    void deveManterAsAreasPintadasNoMesmoQuadradoAoMudarOTamanhoDaArena() {
        combate.aplicarEfeitos(celulas(4, 2, 19, 14), celulas(0, 0));

        combate.configurarArena(10, 10, 1.5);

        assertEquals(10, combate.getLarguraDaArena());
        assertEquals(celulas(4, 2), combate.getSombra());
        assertEquals(celulas(0, 0), combate.getNevoa());
    }

    @Test
    void deveManterASombraNoMesmoPontoDoMapaAoCalibrarAGrade() {
        comFundo();
        combate.aplicarEfeitos(celulas(4, 6), null);

        combate.calibrarGrade(50, 0, 0, true, 1.5);

        assertEquals(celulas(8, 12, 9, 12, 8, 13, 9, 13), combate.getSombra());
    }

    @Test
    void deveEsconderOsMonstrosEnquantoOMapaEstaEmPreparoAteOMestreMostrar() {
        Combate.Entrada goblin = goblinEm(10, 5);

        combate.definirFundo(2000, 1500, FUNDO_ENVIADO, true);
        combate.calibrarGrade(50, 0, 0, true, 1.5);

        assertTrue(combate.mapaEmPreparo());
        assertTrue(combate.escondidaDosJogadores(goblin));
        assertFalse(combate.escondidaDosJogadores(combate.entrada("20")));

        combate.mostrarMapa();

        assertFalse(combate.mapaEmPreparo());
        assertFalse(combate.escondidaDosJogadores(goblin));
        assertThrows(IllegalStateException.class, () -> combate.mostrarMapa());
    }

    @Test
    void deveGuardarASombraEANevoaNoRetratoDoCombate() {
        combate.aplicarEfeitos(celulas(1, 1), celulas(2, 2));

        Combate restaurado = Combate.restaurar(combate.retrato());

        assertEquals(celulas(1, 1), restaurado.getSombra());
        assertEquals(celulas(2, 2), restaurado.getNevoa());
    }

    @Test
    void deveGuardarCadaClimaNaSuaCamadaSemMexerNasOutras() {
        combate.aplicarEfeitos(celulas(1, 1), null);

        combate.aplicarEfeitos(Map.of(Combate.Camada.CHUVA, celulas(2, 2), Combate.Camada.BRASAS, celulas(3, 3)));
        combate.aplicarEfeitos(Map.of(Combate.Camada.NEVE, celulas(4, 4)));

        assertEquals(celulas(1, 1), combate.getSombra());
        assertEquals(celulas(2, 2), combate.getEfeito(Combate.Camada.CHUVA));
        assertEquals(celulas(4, 4), combate.getEfeito(Combate.Camada.NEVE));
        assertEquals(celulas(3, 3), combate.getEfeito(Combate.Camada.BRASAS));
        assertTrue(combate.getNevoa().isEmpty());
    }

    @Test
    void deveManterOsClimasNoMesmoPontoDoMapaENoRetrato() {
        comFundo();
        combate.aplicarEfeitos(Map.of(Combate.Camada.CHUVA, celulas(4, 6)));

        combate.calibrarGrade(50, 0, 0, true, 1.5);
        Combate restaurado = Combate.restaurar(combate.retrato());

        assertEquals(celulas(8, 12, 9, 12, 8, 13, 9, 13), restaurado.getEfeito(Combate.Camada.CHUVA));
    }

    @Test
    void naoDeveEsconderMonstroNaChuvaNaNeveOuNasBrasas() {
        Combate.Entrada goblin = goblinEm(10, 5);

        combate.aplicarEfeitos(Map.of(Combate.Camada.CHUVA, celulas(10, 5), Combate.Camada.NEVE, celulas(10, 5),
                Combate.Camada.BRASAS, celulas(10, 5)));

        assertFalse(combate.escondidaDosJogadores(goblin));
    }

    @Test
    void deveMarcarACargaEmTodosOsTokensDaMesmaFicha() {
        Combate outro = new Combate("c2", "Combate 2", MESTRE, Instant.parse("2026-10-30T12:00:00Z"));
        outro.adicionarJogador(20L, "Aria", "Lyra", 2, 2, 120L, new Combate.Vida(20, 20));
        outro.adicionarMonstro(500L, "Goblin", "Goblin 1", "Mestre", 2, 0);
        outro.adicionarMonstro(500L, "Goblin", "Goblin 2", "Mestre", 2, 0);

        assertTrue(outro.atualizarCargaDaFicha(500L, NivelDeCarga.SOBRECARGA_PESADA));
        assertFalse(outro.atualizarCargaDaFicha(500L, NivelDeCarga.SOBRECARGA_PESADA));

        assertEquals(NivelDeCarga.SOBRECARGA_PESADA, outro.entrada("monstro-1").getCarga());
        assertEquals(NivelDeCarga.SOBRECARGA_PESADA, outro.entrada("monstro-2").getCarga());
        assertEquals(NivelDeCarga.NORMAL, outro.entrada("20").getCarga());
        assertEquals(NivelDeCarga.SOBRECARGA_PESADA,
                Combate.restaurar(outro.retrato()).entrada("monstro-2").getCarga());
    }

    @Test
    void deveDarUmaCorDeReguaDiferenteParaCadaJogadorAoEntrarNoCombate() {
        List<String> cores = List.of("20", "30", "40").stream()
                .map(id -> combate.entrada(id).getCorDaRegua())
                .toList();

        assertEquals(3, Set.copyOf(cores).size());
        assertTrue(Combate.CORES_DA_REGUA.containsAll(cores));
    }

    @Test
    void deveDeixarOsMonstrosSemCorDeReguaEDarAoMestreUmaCorSoDele() {
        combate.adicionarMonstro(500L, "Goblin", "Goblin", "Mestre", 2, 1, false);

        assertNull(combate.entrada("monstro-1").getCorDaRegua());
        assertEquals(Combate.COR_DA_REGUA_DO_MESTRE, combate.corDaReguaDe(MESTRE));
        assertEquals(combate.entrada("30").getCorDaRegua(), combate.corDaReguaDe(30L));
        assertFalse(Combate.CORES_DA_REGUA.contains(Combate.COR_DA_REGUA_DO_MESTRE));
    }

    @Test
    void deveRepetirCorDeReguaSoQuandoTodasAsCoresJaEstaoEmUso() {
        Combate cheio = new Combate("c2", "Cheio", MESTRE, Instant.parse("2026-10-30T12:00:00Z"));
        int totalDeCores = Combate.CORES_DA_REGUA.size();
        for (long jogador = 1; jogador <= totalDeCores; jogador++) {
            cheio.adicionarJogador(100L + jogador, "Jogador", "Personagem " + jogador, 0, 0);
        }

        Set<String> usadas = cheio.entradasEmOrdem().stream()
                .map(Combate.Entrada::getCorDaRegua)
                .collect(Collectors.toSet());
        assertEquals(Set.copyOf(Combate.CORES_DA_REGUA), usadas);

        cheio.adicionarJogador(999L, "Extra", "Extra", 0, 0);
        assertTrue(Combate.CORES_DA_REGUA.contains(cheio.entrada("999").getCorDaRegua()));
    }

    @Test
    void deveManterACorDaReguaAoRestaurarOCombate() {
        Combate restaurado = Combate.restaurar(combate.retrato());

        for (String id : List.of("20", "30", "40")) {
            assertEquals(combate.entrada(id).getCorDaRegua(), restaurado.entrada(id).getCorDaRegua());
        }
    }

    @Test
    void deveDarCoresDiferentesAosJogadoresDeUmCombateSalvoAntesDasCores() {
        RetratoDoCombate retrato = combate.retrato();
        RetratoDoCombate antigo = new RetratoDoCombate(retrato.id(), retrato.nome(), retrato.mestreId(),
                retrato.criadoEm(), retrato.fase(), retrato.rodada(), retrato.indiceDoTurno(),
                retrato.monstrosAdicionados(), retrato.larguraDaArena(), retrato.alturaDaArena(),
                retrato.metrosPorQuadrado(), retrato.fundo(), retrato.efeitos(),
                retrato.entradas().stream().map(CombateTest::semCorDaRegua).toList());

        Combate restaurado = Combate.restaurar(antigo);

        List<String> cores = restaurado.entradasEmOrdem().stream().map(Combate.Entrada::getCorDaRegua).toList();
        assertEquals(3, Set.copyOf(cores).size());
        assertTrue(Combate.CORES_DA_REGUA.containsAll(cores));
    }

    private static RetratoDoCombate.Entrada semCorDaRegua(RetratoDoCombate.Entrada entrada) {
        return new RetratoDoCombate.Entrada(entrada.id(), entrada.posicaoNaOrdem(), entrada.tipo(),
                entrada.controladorId(), entrada.personagemId(), entrada.grupo(), entrada.nomeJogador(),
                entrada.nomePersonagem(), entrada.modificadorDestreza(), entrada.bonusIniciativa(),
                entrada.iniciativa(), entrada.rerolagemLiberada(), entrada.aguardandoFimDoTurno(), entrada.oculto(),
                entrada.reacaoUsada(), entrada.reacaoAberta(), entrada.posicao(), entrada.tamanho(),
                entrada.categoria(), entrada.vida(), entrada.vidaVisivel(), entrada.carga(), null);
    }

    @Test
    void deveMedirNaCorDeQuemMede() {
        ReguaDaArena regua = combate.medir(20L, "Lyra", 1, 2, 4, 6);
        ReguaDaArena doMestre = combate.medir(MESTRE, "Mestre", 0, 0, null, null);
        ReguaDaArena apagada = combate.medir(20L, "Lyra", null, null, null, null);

        assertEquals(new ReguaDaArena("c1", 20L, "Lyra", combate.entrada("20").getCorDaRegua(),
                new Combate.Posicao(1, 2), new Combate.Posicao(4, 6)), regua);
        assertEquals(Combate.COR_DA_REGUA_DO_MESTRE, doMestre.cor());
        assertNull(doMestre.destino());
        assertNull(apagada.origem());
        assertNull(apagada.destino());
    }

    @Test
    void deveRecusarAReguaForaDaArena() {
        IllegalArgumentException inicio = assertThrows(IllegalArgumentException.class,
                () -> combate.medir(20L, "Lyra", 20, 0, null, null));
        IllegalArgumentException fim = assertThrows(IllegalArgumentException.class,
                () -> combate.medir(20L, "Lyra", 0, 0, 0, 15));

        assertEquals("A régua precisa começar dentro da Arena.", inicio.getMessage());
        assertEquals("A régua precisa terminar dentro da Arena.", fim.getMessage());
    }
}
