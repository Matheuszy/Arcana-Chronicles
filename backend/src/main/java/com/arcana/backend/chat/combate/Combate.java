package com.arcana.backend.chat.combate;

import com.arcana.backend.character.model.NivelDeCarga;

import java.time.Instant;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

public class Combate {

    public enum Fase {
        INICIATIVA,
        EM_ANDAMENTO
    }

    public enum TipoEntrada {
        JOGADOR,
        MONSTRO
    }

    public enum TipoReacao {
        ATAQUE_DE_OPORTUNIDADE("Ataque de oportunidade"),
        OUTRA("Reação");

        private final String rotulo;

        TipoReacao(String rotulo) {
            this.rotulo = rotulo;
        }

        public String getRotulo() {
            return rotulo;
        }
    }

    public enum Tamanho {
        MINUSCULO(1),
        PEQUENO(1),
        MEDIO(1),
        GRANDE(2),
        ENORME(3),
        IMENSO(4);

        private final int lado;

        Tamanho(int lado) {
            this.lado = lado;
        }

        public int getLado() {
            return lado;
        }
    }

    public enum Camada {
        SOMBRA,
        NEVOA,
        CHUVA,
        NEVE,
        BRASAS
    }

    public enum Categoria {
        JOGADOR,
        ALIADO,
        MONSTRO,
        CHEFE
    }

    public record Posicao(int x, int y) {}

    public record Fundo(
            int larguraPx,
            int alturaPx,
            Instant atualizadoEm,
            int quadradoPx,
            int deslocamentoXPx,
            int deslocamentoYPx,
            boolean linhasVisiveis,
            boolean emPreparo
    ) {

        public Fundo(int larguraPx, int alturaPx, Instant atualizadoEm, int quadradoPx, int deslocamentoXPx,
                     int deslocamentoYPx, boolean linhasVisiveis) {
            this(larguraPx, alturaPx, atualizadoEm, quadradoPx, deslocamentoXPx, deslocamentoYPx, linhasVisiveis,
                    false);
        }

        int colunas() {
            return ladoDaGrade(larguraPx, deslocamentoXPx, quadradoPx);
        }

        int linhas() {
            return ladoDaGrade(alturaPx, deslocamentoYPx, quadradoPx);
        }

        private static int ladoDaGrade(int px, int deslocamento, int quadrado) {
            return Math.max(LADO_MINIMO_DA_ARENA, Math.min(LADO_MAXIMO_DA_ARENA, (px - deslocamento) / quadrado));
        }
    }

    public record Vida(int atual, int maxima) {

        private static final int PASSOS_DA_BARRA = 20;

        public static Vida daFicha(Integer atual, Integer maxima) {
            if (maxima == null || maxima < 1) {
                return null;
            }
            return new Vida(atual == null ? maxima : Math.max(0, atual), maxima);
        }

        public static Vida cheia(Integer maxima) {
            return daFicha(maxima, maxima);
        }

        public int percentual() {
            if (atual <= 0) {
                return 0;
            }
            int passos = (int) Math.ceil(atual * (double) PASSOS_DA_BARRA / maxima);
            return Math.min(100, passos * (100 / PASSOS_DA_BARRA));
        }
    }

    public record Reacao(TipoReacao tipo, String descricao) {

        public String rotulo() {
            if (descricao == null) {
                return tipo.getRotulo();
            }
            return tipo == TipoReacao.OUTRA ? descricao : tipo.getRotulo() + ": " + descricao;
        }
    }

    public static class Entrada {

        private final String id;
        private final TipoEntrada tipo;
        private final Long controladorId;
        private final Long personagemId;
        private final String grupo;
        private final String nomeJogador;
        private final String nomePersonagem;
        private final int modificadorDestreza;
        private final int bonusIniciativa;
        private Iniciativa iniciativa;
        private boolean rerolagemLiberada;
        private boolean aguardandoFimDoTurno;
        private boolean oculto;
        private boolean reacaoUsada;
        private Reacao reacaoAberta;
        private Posicao posicao;
        private Tamanho tamanho = Tamanho.MEDIO;
        private Categoria categoria;
        private Vida vida;
        private boolean vidaVisivel;
        private NivelDeCarga carga = NivelDeCarga.NORMAL;
        private String corDaRegua;

        Entrada(String id, TipoEntrada tipo, Long controladorId, Long personagemId, String grupo,
                String nomeJogador, String nomePersonagem, int modificadorDestreza, int bonusIniciativa) {
            this.id = id;
            this.tipo = tipo;
            this.controladorId = controladorId;
            this.personagemId = personagemId;
            this.grupo = grupo;
            this.nomeJogador = nomeJogador;
            this.nomePersonagem = nomePersonagem;
            this.modificadorDestreza = modificadorDestreza;
            this.bonusIniciativa = bonusIniciativa;
        }

        public String getId() {
            return id;
        }

        public TipoEntrada getTipo() {
            return tipo;
        }

        public Long getControladorId() {
            return controladorId;
        }

        public Long getPersonagemId() {
            return personagemId;
        }

        public String getGrupo() {
            return grupo;
        }

        public String getNomeJogador() {
            return nomeJogador;
        }

        public String getNomePersonagem() {
            return nomePersonagem;
        }

        public int getModificadorDestreza() {
            return modificadorDestreza;
        }

        public int getBonusIniciativa() {
            return bonusIniciativa;
        }

        public Iniciativa getIniciativa() {
            return iniciativa;
        }

        public boolean isRerolagemLiberada() {
            return rerolagemLiberada;
        }

        public boolean isAguardandoFimDoTurno() {
            return aguardandoFimDoTurno;
        }

        public boolean isOculto() {
            return oculto;
        }

        public boolean isReacaoUsada() {
            return reacaoUsada;
        }

        public Reacao getReacaoAberta() {
            return reacaoAberta;
        }

        public Posicao getPosicao() {
            return posicao;
        }

        public Tamanho getTamanho() {
            return tamanho;
        }

        public Vida getVida() {
            return vida;
        }

        public boolean isVidaVisivel() {
            return vidaVisivel;
        }

        public NivelDeCarga getCarga() {
            return carga;
        }

        public String getCorDaRegua() {
            return corDaRegua;
        }

        public Categoria getCategoria() {
            return categoria != null ? categoria : tipo == TipoEntrada.JOGADOR ? Categoria.JOGADOR : Categoria.MONSTRO;
        }

        public boolean aguardandoRolagem() {
            return iniciativa == null || rerolagemLiberada;
        }

        private int lado() {
            return tamanho.getLado();
        }

        private boolean sobrepoe(int x, int y, int lado) {
            return posicao != null
                    && x < posicao.x() + lado() && posicao.x() < x + lado
                    && y < posicao.y() + lado() && posicao.y() < y + lado;
        }
    }

    public static final int LADO_MINIMO_DA_ARENA = 5;
    public static final int LADO_MAXIMO_DA_ARENA = 50;
    public static final int LARGURA_PADRAO_DA_ARENA = 20;
    public static final int ALTURA_PADRAO_DA_ARENA = 15;
    public static final double METROS_PADRAO_POR_QUADRADO = 1.5;
    public static final int QUADRADO_MINIMO_PX = 10;
    public static final int QUADRADO_MAXIMO_PX = 400;

    public static final String COR_DA_REGUA_DO_MESTRE = "#f2c14e";
    public static final List<String> CORES_DA_REGUA = List.of(
            "#ff4d4d", "#4cd964", "#4da3ff", "#ff9f40", "#b57cff", "#3fe0d0", "#ff5fd2", "#c6f432", "#f5f5f5");

    private static final String PREFIXO_MONSTRO = "monstro-";

    private final String id;
    private final String nome;
    private final Long mestreId;
    private final Instant criadoEm;
    private final Map<String, Entrada> entradas = new LinkedHashMap<>();
    private Fase fase = Fase.INICIATIVA;
    private List<String> ordem = List.of();
    private int indiceDoTurno;
    private int rodada = 1;
    private int monstrosAdicionados;
    private int larguraDaArena = LARGURA_PADRAO_DA_ARENA;
    private int alturaDaArena = ALTURA_PADRAO_DA_ARENA;
    private double metrosPorQuadrado = METROS_PADRAO_POR_QUADRADO;
    private Fundo fundo;
    private final Map<Camada, BitSet> efeitos = new EnumMap<>(Camada.class);

    public Combate(String id, String nome, Long mestreId, Instant criadoEm) {
        this.id = id;
        this.nome = nome;
        this.mestreId = mestreId;
        this.criadoEm = criadoEm;
    }

    public static String idDoJogador(Long jogadorId) {
        return String.valueOf(jogadorId);
    }

    public static Combate restaurar(RetratoDoCombate retrato) {
        Combate combate = new Combate(retrato.id(), retrato.nome(), retrato.mestreId(), retrato.criadoEm());
        combate.fase = retrato.fase();
        combate.rodada = retrato.rodada();
        combate.indiceDoTurno = retrato.indiceDoTurno();
        combate.monstrosAdicionados = retrato.monstrosAdicionados();
        combate.larguraDaArena = retrato.larguraDaArena();
        combate.alturaDaArena = retrato.alturaDaArena();
        combate.metrosPorQuadrado = retrato.metrosPorQuadrado();
        combate.fundo = retrato.fundo();
        if (retrato.efeitos() != null) {
            retrato.efeitos().forEach((camada, celulas) -> combate.efeitos.put(camada, (BitSet) celulas.clone()));
        }
        List<RetratoDoCombate.Entrada> naOrdem = new ArrayList<>();
        for (RetratoDoCombate.Entrada salva : retrato.entradas()) {
            Entrada entrada = new Entrada(salva.id(), salva.tipo(), salva.controladorId(), salva.personagemId(),
                    salva.grupo(), salva.nomeJogador(), salva.nomePersonagem(), salva.modificadorDestreza(),
                    salva.bonusIniciativa());
            entrada.iniciativa = salva.iniciativa();
            entrada.rerolagemLiberada = salva.rerolagemLiberada();
            entrada.aguardandoFimDoTurno = salva.aguardandoFimDoTurno();
            entrada.oculto = salva.oculto();
            entrada.reacaoUsada = salva.reacaoUsada();
            entrada.reacaoAberta = salva.reacaoAberta();
            entrada.tamanho = salva.tamanho() == null ? Tamanho.MEDIO : salva.tamanho();
            entrada.posicao = salva.posicao();
            entrada.categoria = salva.categoria();
            entrada.vida = salva.vida();
            entrada.vidaVisivel = salva.vidaVisivel();
            entrada.carga = salva.carga() == null ? NivelDeCarga.NORMAL : salva.carga();
            entrada.corDaRegua = salva.corDaRegua();
            combate.entradas.put(entrada.id, entrada);
            if (salva.posicaoNaOrdem() != null) {
                naOrdem.add(salva);
            }
        }
        combate.ordem = naOrdem.stream()
                .sorted(Comparator.comparingInt(RetratoDoCombate.Entrada::posicaoNaOrdem))
                .map(RetratoDoCombate.Entrada::id)
                .toList();
        if (combate.emAndamento() && (combate.ordem.isEmpty() || combate.indiceDoTurno >= combate.ordem.size())) {
            combate.indiceDoTurno = 0;
        }
        combate.entradas.values().stream()
                .filter(entrada -> entrada.posicao == null)
                .forEach(combate::posicionarAutomaticamente);
        combate.entradas.values().forEach(combate::darCorDaRegua);
        return combate;
    }

    public RetratoDoCombate retrato() {
        List<RetratoDoCombate.Entrada> salvas = entradas.values().stream()
                .map(entrada -> new RetratoDoCombate.Entrada(entrada.id, posicaoNaOrdem(entrada.id), entrada.tipo,
                        entrada.controladorId, entrada.personagemId, entrada.grupo, entrada.nomeJogador,
                        entrada.nomePersonagem, entrada.modificadorDestreza, entrada.bonusIniciativa,
                        entrada.iniciativa, entrada.rerolagemLiberada, entrada.aguardandoFimDoTurno, entrada.oculto,
                        entrada.reacaoUsada, entrada.reacaoAberta, entrada.posicao, entrada.tamanho, entrada.getCategoria(),
                        entrada.vida, entrada.vidaVisivel, entrada.carga, entrada.corDaRegua))
                .toList();
        return new RetratoDoCombate(id, nome, mestreId, criadoEm, fase, rodada, indiceDoTurno, monstrosAdicionados,
                larguraDaArena, alturaDaArena, metrosPorQuadrado, fundo, getEfeitos(), salvas);
    }

    private Integer posicaoNaOrdem(String entradaId) {
        int posicao = ordem.indexOf(entradaId);
        return posicao < 0 ? null : posicao;
    }

    public String getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Long getMestreId() {
        return mestreId;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Fase getFase() {
        return fase;
    }

    public int getRodada() {
        return rodada;
    }

    public int getLarguraDaArena() {
        return larguraDaArena;
    }

    public int getAlturaDaArena() {
        return alturaDaArena;
    }

    public double getMetrosPorQuadrado() {
        return metrosPorQuadrado;
    }

    public Fundo getFundo() {
        return fundo;
    }

    public BitSet getEfeito(Camada camada) {
        return (BitSet) celulasDe(camada).clone();
    }

    public BitSet getSombra() {
        return getEfeito(Camada.SOMBRA);
    }

    public BitSet getNevoa() {
        return getEfeito(Camada.NEVOA);
    }

    public Map<Camada, BitSet> getEfeitos() {
        Map<Camada, BitSet> copia = new EnumMap<>(Camada.class);
        for (Camada camada : Camada.values()) {
            copia.put(camada, getEfeito(camada));
        }
        return copia;
    }

    private BitSet celulasDe(Camada camada) {
        return efeitos.computeIfAbsent(camada, vazia -> new BitSet());
    }

    public boolean escondidaDosJogadores(Entrada entrada) {
        return entrada.oculto
                || (entrada.tipo == TipoEntrada.MONSTRO && (mapaEmPreparo() || cobertaPelaSombra(entrada)));
    }

    public boolean mapaEmPreparo() {
        return fundo != null && fundo.emPreparo();
    }

    public boolean cobertaPelaSombra(Entrada entrada) {
        BitSet sombra = celulasDe(Camada.SOMBRA);
        if (entrada.posicao == null || sombra.isEmpty()) {
            return false;
        }
        int lado = entrada.lado();
        for (int y = entrada.posicao.y(); y < entrada.posicao.y() + lado; y++) {
            for (int x = entrada.posicao.x(); x < entrada.posicao.x() + lado; x++) {
                if (x >= larguraDaArena || y >= alturaDaArena || !sombra.get(y * larguraDaArena + x)) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean emAndamento() {
        return fase == Fase.EM_ANDAMENTO;
    }

    public boolean semJogadores() {
        return entradas.values().stream().noneMatch(entrada -> entrada.tipo == TipoEntrada.JOGADOR);
    }

    public String idDoTurno() {
        return emAndamento() ? ordem.get(indiceDoTurno) : null;
    }

    public Long controladorDoTurno() {
        return emAndamento() ? entradas.get(ordem.get(indiceDoTurno)).controladorId : null;
    }

    public boolean turnoOculto() {
        return emAndamento() && escondidaDosJogadores(entradas.get(ordem.get(indiceDoTurno)));
    }

    public List<Entrada> entradasEmOrdem() {
        if (!emAndamento()) {
            return List.copyOf(entradas.values());
        }
        List<Entrada> emOrdem = new ArrayList<>(ordem.stream().map(entradas::get).toList());
        entradas.values().stream()
                .filter(entrada -> !ordem.contains(entrada.id))
                .forEach(emOrdem::add);
        return List.copyOf(emOrdem);
    }

    public long monstrosDoGrupo(String grupo) {
        return entradas.values().stream()
                .filter(entrada -> entrada.tipo == TipoEntrada.MONSTRO && grupo.equals(entrada.grupo))
                .count();
    }

    public Entrada entrada(String entradaId) {
        Entrada entrada = entradas.get(entradaId);
        if (entrada == null) {
            throw new IllegalStateException("Este jogador não participa do combate.");
        }
        return entrada;
    }

    public boolean temJogador(Long jogadorId) {
        return entradas.containsKey(idDoJogador(jogadorId));
    }

    public Set<Long> jogadores() {
        return entradas.values().stream()
                .filter(entrada -> entrada.tipo == TipoEntrada.JOGADOR)
                .map(Entrada::getControladorId)
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean controlaAlgumaEntrada(Long userId) {
        return entradas.values().stream().anyMatch(entrada -> entrada.controladorId.equals(userId));
    }

    public List<String> nomesDosJogadores() {
        return entradasEmOrdem().stream()
                .filter(entrada -> entrada.tipo == TipoEntrada.JOGADOR)
                .map(Entrada::getNomePersonagem)
                .toList();
    }

    public boolean podeRolarLivremente(Long userId) {
        return emAndamento() && userId != null
                && (userId.equals(controladorDoTurno()) || reacaoAbertaDe(userId).isPresent());
    }

    public Optional<Entrada> reacaoAbertaDe(Long userId) {
        return entradas.values().stream()
                .filter(entrada -> entrada.reacaoAberta != null && entrada.controladorId.equals(userId))
                .findFirst();
    }

    void adicionarJogador(Long jogadorId, String nomeJogador, String nomePersonagem, int modificadorDestreza,
                          int bonusIniciativa) {
        adicionarJogador(jogadorId, nomeJogador, nomePersonagem, modificadorDestreza, bonusIniciativa, null);
    }

    void adicionarJogador(Long jogadorId, String nomeJogador, String nomePersonagem, int modificadorDestreza,
                          int bonusIniciativa, Long personagemId) {
        adicionarJogador(jogadorId, nomeJogador, nomePersonagem, modificadorDestreza, bonusIniciativa, personagemId,
                null);
    }

    void adicionarJogador(Long jogadorId, String nomeJogador, String nomePersonagem, int modificadorDestreza,
                          int bonusIniciativa, Long personagemId, Vida vida) {
        String entradaId = idDoJogador(jogadorId);
        if (entradas.containsKey(entradaId)) {
            throw new IllegalStateException(nomePersonagem + " já está neste combate.");
        }
        Entrada jogador = new Entrada(entradaId, TipoEntrada.JOGADOR, jogadorId, personagemId, null, nomeJogador,
                nomePersonagem, modificadorDestreza, bonusIniciativa);
        jogador.vida = vida;
        adicionar(jogador);
    }

    void adicionarMonstro(Long personagemId, String grupo, String nomeMonstro, String nomeMestre,
                          int modificadorDestreza, int bonusIniciativa) {
        adicionarMonstro(personagemId, grupo, nomeMonstro, nomeMestre, modificadorDestreza, bonusIniciativa, false);
    }

    void adicionarMonstro(Long personagemId, String grupo, String nomeMonstro, String nomeMestre,
                          int modificadorDestreza, int bonusIniciativa, boolean oculto) {
        adicionarMonstro(personagemId, grupo, nomeMonstro, nomeMestre, modificadorDestreza, bonusIniciativa, oculto,
                Categoria.MONSTRO);
    }

    void adicionarMonstro(Long personagemId, String grupo, String nomeMonstro, String nomeMestre,
                          int modificadorDestreza, int bonusIniciativa, boolean oculto, Categoria categoria) {
        adicionarMonstro(personagemId, grupo, nomeMonstro, nomeMestre, modificadorDestreza, bonusIniciativa, oculto,
                categoria, null);
    }

    void adicionarMonstro(Long personagemId, String grupo, String nomeMonstro, String nomeMestre,
                          int modificadorDestreza, int bonusIniciativa, boolean oculto, Categoria categoria,
                          Vida vida) {
        String entradaId = PREFIXO_MONSTRO + (++monstrosAdicionados);
        Entrada monstro = new Entrada(entradaId, TipoEntrada.MONSTRO, mestreId, personagemId, grupo,
                nomeMestre, nomeMonstro, modificadorDestreza, bonusIniciativa);
        monstro.oculto = oculto;
        monstro.categoria = categoria;
        monstro.vida = vida;
        adicionar(monstro);
    }

    List<String> revelar(List<String> entradaIds) {
        List<Entrada> escolhidas = entradaIds.stream().map(this::entrada).toList();
        for (Entrada entrada : escolhidas) {
            if (!entrada.oculto) {
                throw new IllegalStateException(entrada.nomePersonagem + " já está visível para os jogadores.");
            }
        }
        escolhidas.forEach(entrada -> entrada.oculto = false);
        escolhidas.stream()
                .filter(entrada -> entrada.posicao != null && !cabe(entrada, entrada.posicao.x(), entrada.posicao.y(), true))
                .forEach(entrada -> entrada.posicao = espacoLivreMaisProximo(entrada, entrada.posicao.x(), entrada.posicao.y()));
        return escolhidas.stream().map(Entrada::getNomePersonagem).toList();
    }

    void ajustarVida(String entradaId, int atual) {
        Entrada entrada = exigirFichaDoMestre(entradaId);
        if (entrada.vida == null) {
            throw new IllegalStateException(entrada.nomePersonagem + " não tem vida máxima na ficha.");
        }
        int maxima = entrada.vida.maxima();
        entrada.vida = new Vida(Math.max(0, Math.min(atual, maxima)), maxima);
    }

    void mostrarVida(String entradaId, boolean visivel) {
        exigirFichaDoMestre(entradaId).vidaVisivel = visivel;
    }

    boolean atualizarVidaDaFicha(Long personagemId, Vida vida) {
        boolean fichaDeJogador = entradas.values().stream()
                .anyMatch(entrada -> entrada.tipo == TipoEntrada.JOGADOR && personagemId.equals(entrada.personagemId));
        boolean fichaComUmToken = tokensDaFicha(personagemId) == 1;
        boolean alterou = false;
        for (Entrada entrada : entradas.values()) {
            if (!personagemId.equals(entrada.personagemId)
                    || (fichaDeJogador && entrada.tipo != TipoEntrada.JOGADOR)) {
                continue;
            }
            Vida nova = entrada.tipo == TipoEntrada.JOGADOR || fichaComUmToken
                    ? vida
                    : comMaximaDaFicha(entrada.vida, vida);
            if (!Objects.equals(entrada.vida, nova)) {
                entrada.vida = nova;
                alterou = true;
            }
        }
        return alterou;
    }

    long tokensDaFicha(Long personagemId) {
        return entradas.values().stream()
                .filter(entrada -> entrada.tipo == TipoEntrada.MONSTRO && personagemId.equals(entrada.personagemId))
                .count();
    }

    private static Vida comMaximaDaFicha(Vida doToken, Vida daFicha) {
        if (daFicha == null) {
            return doToken;
        }
        if (doToken == null) {
            return Vida.cheia(daFicha.maxima());
        }
        return new Vida(Math.min(doToken.atual(), daFicha.maxima()), daFicha.maxima());
    }

    boolean atualizarCargaDaFicha(Long personagemId, NivelDeCarga nivel) {
        if (personagemId == null || nivel == null) {
            return false;
        }
        boolean alterou = false;
        for (Entrada entrada : entradas.values()) {
            if (personagemId.equals(entrada.personagemId) && entrada.carga != nivel) {
                entrada.carga = nivel;
                alterou = true;
            }
        }
        return alterou;
    }

    private Entrada exigirFichaDoMestre(String entradaId) {
        Entrada entrada = entrada(entradaId);
        if (entrada.tipo != TipoEntrada.MONSTRO) {
            throw new IllegalStateException("A vida de " + entrada.nomePersonagem + " vem da ficha do jogador.");
        }
        return entrada;
    }

    void declararReacao(String entradaId, Reacao reacao) {
        Entrada entrada = consumirReacao(entradaId);
        entrada.reacaoAberta = reacao;
    }

    void usarReacaoParaAjudar(String entradaId) {
        consumirReacao(entradaId);
    }

    private Entrada consumirReacao(String entradaId) {
        Entrada entrada = entrada(entradaId);
        if (!emAndamento() || !ordem.contains(entradaId)) {
            throw new IllegalStateException("A reação só pode ser usada depois de rolar a iniciativa.");
        }
        if (entrada.oculto) {
            throw new IllegalStateException("Revele " + entrada.nomePersonagem + " antes de usar a reação.");
        }
        if (entradaId.equals(idDoTurno())) {
            throw new IllegalStateException("A reação é usada fora do próprio turno.");
        }
        if (entrada.reacaoUsada) {
            throw new IllegalStateException(entrada.nomePersonagem
                    + " já usou a reação nesta rodada. Ela volta no início do próximo turno.");
        }
        entrada.reacaoUsada = true;
        return entrada;
    }

    void encerrarReacao(String entradaId) {
        Entrada entrada = entrada(entradaId);
        if (entrada.reacaoAberta == null) {
            throw new IllegalStateException("Não há reação aberta para encerrar.");
        }
        entrada.reacaoAberta = null;
    }

    private void adicionar(Entrada entrada) {
        entrada.aguardandoFimDoTurno = emAndamento();
        posicionarAutomaticamente(entrada);
        darCorDaRegua(entrada);
        entradas.put(entrada.id, entrada);
    }

    private void darCorDaRegua(Entrada entrada) {
        if (entrada.tipo != TipoEntrada.JOGADOR || entrada.corDaRegua != null) {
            return;
        }
        Set<String> emUso = entradas.values().stream()
                .map(Entrada::getCorDaRegua)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<String> livres = CORES_DA_REGUA.stream().filter(cor -> !emUso.contains(cor)).toList();
        List<String> opcoes = livres.isEmpty() ? CORES_DA_REGUA : livres;
        entrada.corDaRegua = opcoes.get(ThreadLocalRandom.current().nextInt(opcoes.size()));
    }

    public String corDaReguaDe(Long userId) {
        if (mestreId.equals(userId)) {
            return COR_DA_REGUA_DO_MESTRE;
        }
        Entrada jogador = entradas.get(idDoJogador(userId));
        return jogador == null ? null : jogador.corDaRegua;
    }

    ReguaDaArena medir(Long autorId, String autor, Integer x, Integer y, Integer xDestino, Integer yDestino) {
        String cor = corDaReguaDe(autorId);
        if (x == null || y == null) {
            return new ReguaDaArena(id, autorId, autor, cor, null, null);
        }
        if (!dentroDaArena(x, y, 1)) {
            throw new IllegalArgumentException("A régua precisa começar dentro da Arena.");
        }
        Posicao destino = null;
        if (xDestino != null && yDestino != null) {
            if (!dentroDaArena(xDestino, yDestino, 1)) {
                throw new IllegalArgumentException("A régua precisa terminar dentro da Arena.");
            }
            destino = new Posicao(xDestino, yDestino);
        }
        return new ReguaDaArena(id, autorId, autor, cor, new Posicao(x, y), destino);
    }

    void moverToken(String entradaId, int x, int y, Long autorId, boolean autorEhMestre) {
        Entrada entrada = entrada(entradaId);
        if (!autorEhMestre) {
            exigirJogadorNoProprioTurno(entrada, autorId);
        }
        if (!dentroDaArena(x, y, entrada.lado())) {
            throw new IllegalArgumentException("O token precisa ficar dentro da Arena.");
        }
        if (!cabe(entrada, x, y, autorEhMestre)) {
            throw new IllegalStateException("Esse espaço já está ocupado.");
        }
        entrada.posicao = new Posicao(x, y);
    }

    MarcadorDaArena marcar(int x, int y, String autor) {
        if (!dentroDaArena(x, y, 1)) {
            throw new IllegalArgumentException("O marcador precisa ficar dentro da Arena.");
        }
        return new MarcadorDaArena(id, x, y, autor);
    }

    void configurarArena(int largura, int altura, double metros) {
        if (fundo != null) {
            throw new IllegalStateException("Com imagem de fundo, o tamanho da Arena vem da calibração da grade.");
        }
        if (largura < LADO_MINIMO_DA_ARENA || largura > LADO_MAXIMO_DA_ARENA
                || altura < LADO_MINIMO_DA_ARENA || altura > LADO_MAXIMO_DA_ARENA) {
            throw new IllegalArgumentException("A Arena deve ter entre " + LADO_MINIMO_DA_ARENA + " e "
                    + LADO_MAXIMO_DA_ARENA + " quadrados de largura e de altura.");
        }
        exigirMetrosValidos(metros);
        int larguraAnterior = larguraDaArena;
        int alturaAnterior = alturaDaArena;
        Map<String, Posicao> posicoesAnteriores = new LinkedHashMap<>();
        entradas.values().forEach(entrada -> posicoesAnteriores.put(entrada.id, entrada.posicao));
        larguraDaArena = largura;
        alturaDaArena = altura;
        try {
            realocarQuemNaoCabe();
        } catch (IllegalStateException e) {
            larguraDaArena = larguraAnterior;
            alturaDaArena = alturaAnterior;
            entradas.values().forEach(entrada -> entrada.posicao = posicoesAnteriores.get(entrada.id));
            throw new IllegalStateException("A Arena ficaria pequena demais para todos os tokens.");
        }
        remapearEfeitos(larguraAnterior, alturaAnterior, Posicao::new);
        metrosPorQuadrado = metros;
    }

    void aplicarEfeitos(BitSet novaSombra, BitSet novaNevoa) {
        Map<Camada, BitSet> novos = new EnumMap<>(Camada.class);
        if (novaSombra != null) {
            novos.put(Camada.SOMBRA, novaSombra);
        }
        if (novaNevoa != null) {
            novos.put(Camada.NEVOA, novaNevoa);
        }
        aplicarEfeitos(novos);
    }

    void aplicarEfeitos(Map<Camada, BitSet> novos) {
        int celulas = larguraDaArena * alturaDaArena;
        if (novos.values().stream().anyMatch(pintadas -> pintadas.length() > celulas)) {
            throw new IllegalArgumentException("As áreas pintadas precisam ficar dentro da Arena.");
        }
        List<Entrada> escondidasAntes = entradas.values().stream().filter(this::escondidaDosJogadores).toList();
        novos.forEach((camada, pintadas) -> efeitos.put(camada, (BitSet) pintadas.clone()));
        escondidasAntes.stream()
                .filter(entrada -> !escondidaDosJogadores(entrada))
                .filter(entrada -> !cabe(entrada, entrada.posicao.x(), entrada.posicao.y(), true))
                .forEach(entrada -> entrada.posicao = espacoLivreMaisProximo(entrada, entrada.posicao.x(),
                        entrada.posicao.y()));
    }

    void mostrarMapa() {
        if (!mapaEmPreparo()) {
            throw new IllegalStateException("O mapa já está à mostra para os jogadores.");
        }
        fundo = new Fundo(fundo.larguraPx(), fundo.alturaPx(), fundo.atualizadoEm(), fundo.quadradoPx(),
                fundo.deslocamentoXPx(), fundo.deslocamentoYPx(), fundo.linhasVisiveis(), false);
    }

    private void remapearEfeitos(int larguraAnterior, int alturaAnterior,
                                 BiFunction<Integer, Integer, Posicao> celulaAnterior) {
        for (Camada camada : Camada.values()) {
            efeitos.put(camada, remapear(celulasDe(camada), larguraAnterior, alturaAnterior, celulaAnterior));
        }
    }

    private BitSet remapear(BitSet origem, int larguraAnterior, int alturaAnterior,
                            BiFunction<Integer, Integer, Posicao> celulaAnterior) {
        BitSet remapeada = new BitSet();
        if (origem.isEmpty()) {
            return remapeada;
        }
        for (int y = 0; y < alturaDaArena; y++) {
            for (int x = 0; x < larguraDaArena; x++) {
                Posicao antiga = celulaAnterior.apply(x, y);
                if (antiga.x() >= 0 && antiga.y() >= 0 && antiga.x() < larguraAnterior && antiga.y() < alturaAnterior
                        && origem.get(antiga.y() * larguraAnterior + antiga.x())) {
                    remapeada.set(y * larguraDaArena + x);
                }
            }
        }
        return remapeada;
    }

    void definirFundo(int larguraPx, int alturaPx, Instant atualizadoEm) {
        definirFundo(larguraPx, alturaPx, atualizadoEm, false);
    }

    void definirFundo(int larguraPx, int alturaPx, Instant atualizadoEm, boolean emPreparo) {
        if (larguraPx < 1 || alturaPx < 1) {
            throw new IllegalArgumentException("A imagem de fundo precisa ter largura e altura.");
        }
        int quadrado = Math.max(QUADRADO_MINIMO_PX,
                Math.min(QUADRADO_MAXIMO_PX, Math.round((float) larguraPx / larguraDaArena)));
        boolean linhasVisiveis = fundo == null || fundo.linhasVisiveis();
        aplicarGrade(new Fundo(larguraPx, alturaPx, atualizadoEm, quadrado, 0, 0, linhasVisiveis, emPreparo), false);
    }

    void calibrarGrade(int quadradoPx, int deslocamentoXPx, int deslocamentoYPx, boolean linhasVisiveis,
                       double metros) {
        if (fundo == null) {
            throw new IllegalStateException("Envie uma imagem de fundo antes de calibrar a grade.");
        }
        if (quadradoPx < QUADRADO_MINIMO_PX || quadradoPx > QUADRADO_MAXIMO_PX) {
            throw new IllegalArgumentException("O quadrado deve ter entre " + QUADRADO_MINIMO_PX + " e "
                    + QUADRADO_MAXIMO_PX + " pixels da imagem.");
        }
        if (deslocamentoXPx < 0 || deslocamentoYPx < 0 || deslocamentoXPx >= quadradoPx
                || deslocamentoYPx >= quadradoPx) {
            throw new IllegalArgumentException("O deslocamento da grade deve ficar entre 0 e o tamanho do quadrado.");
        }
        exigirMetrosValidos(metros);
        aplicarGrade(new Fundo(fundo.larguraPx(), fundo.alturaPx(), fundo.atualizadoEm(), quadradoPx,
                deslocamentoXPx, deslocamentoYPx, linhasVisiveis, fundo.emPreparo()), true);
        metrosPorQuadrado = metros;
    }

    void removerFundo() {
        if (fundo == null) {
            throw new IllegalStateException("A Arena não tem imagem de fundo.");
        }
        fundo = null;
    }

    private void aplicarGrade(Fundo novo, boolean mantemPontoDoMapa) {
        Fundo anterior = fundo;
        int larguraAnterior = larguraDaArena;
        int alturaAnterior = alturaDaArena;
        Map<String, Posicao> posicoesAnteriores = new LinkedHashMap<>();
        entradas.values().forEach(entrada -> posicoesAnteriores.put(entrada.id, entrada.posicao));
        fundo = novo;
        larguraDaArena = novo.colunas();
        alturaDaArena = novo.linhas();
        try {
            if (mantemPontoDoMapa && anterior != null) {
                manterNoMesmoPontoDoMapa(anterior, novo);
            }
            realocarQuemNaoCabe();
        } catch (IllegalStateException e) {
            fundo = anterior;
            larguraDaArena = larguraAnterior;
            alturaDaArena = alturaAnterior;
            entradas.values().forEach(entrada -> entrada.posicao = posicoesAnteriores.get(entrada.id));
            throw new IllegalStateException("A grade ficaria pequena demais para todos os tokens.");
        }
        if (mantemPontoDoMapa && anterior != null) {
            remapearEfeitos(larguraAnterior, alturaAnterior, (x, y) -> new Posicao(
                    (int) Math.floor((novo.deslocamentoXPx() + (x + 0.5) * novo.quadradoPx() - anterior.deslocamentoXPx())
                            / anterior.quadradoPx()),
                    (int) Math.floor((novo.deslocamentoYPx() + (y + 0.5) * novo.quadradoPx() - anterior.deslocamentoYPx())
                            / anterior.quadradoPx())));
        } else {
            remapearEfeitos(larguraAnterior, alturaAnterior, Posicao::new);
        }
    }

    private void manterNoMesmoPontoDoMapa(Fundo anterior, Fundo novo) {
        Map<String, Posicao> alvos = new LinkedHashMap<>();
        entradas.values().forEach(entrada -> alvos.put(entrada.id, pontoNaNovaGrade(entrada, anterior, novo)));
        entradas.values().forEach(entrada -> entrada.posicao = null);
        for (Entrada entrada : entradas.values()) {
            Posicao alvo = alvos.get(entrada.id);
            if (alvo != null) {
                entrada.posicao = dentroDaArena(alvo.x(), alvo.y(), entrada.lado()) && cabe(entrada, alvo.x(), alvo.y(), true)
                        ? alvo
                        : espacoLivreMaisProximo(entrada, alvo.x(), alvo.y());
            }
        }
    }

    private Posicao pontoNaNovaGrade(Entrada entrada, Fundo anterior, Fundo novo) {
        if (entrada.posicao == null) {
            return null;
        }
        int lado = entrada.lado();
        double centroX = anterior.deslocamentoXPx() + (entrada.posicao.x() + lado / 2.0) * anterior.quadradoPx();
        double centroY = anterior.deslocamentoYPx() + (entrada.posicao.y() + lado / 2.0) * anterior.quadradoPx();
        int x = (int) Math.round((centroX - novo.deslocamentoXPx()) / novo.quadradoPx() - lado / 2.0);
        int y = (int) Math.round((centroY - novo.deslocamentoYPx()) / novo.quadradoPx() - lado / 2.0);
        return new Posicao(Math.max(0, Math.min(x, larguraDaArena - lado)),
                Math.max(0, Math.min(y, alturaDaArena - lado)));
    }

    private static void exigirMetrosValidos(double metros) {
        if (!(metros >= 0.5 && metros <= 10)) {
            throw new IllegalArgumentException("Cada quadrado deve valer entre 0,5 e 10 metros.");
        }
    }

    void mudarTamanho(String entradaId, Tamanho tamanho) {
        if (tamanho == null) {
            throw new IllegalArgumentException("Escolha o tamanho da criatura.");
        }
        Entrada entrada = entrada(entradaId);
        if (tamanho.getLado() > Math.min(larguraDaArena, alturaDaArena)) {
            throw new IllegalStateException("A Arena é pequena demais para uma criatura desse tamanho.");
        }
        Tamanho anterior = entrada.tamanho;
        Posicao origem = entrada.posicao == null ? new Posicao(0, 0) : entrada.posicao;
        entrada.tamanho = tamanho;
        if (dentroDaArena(origem.x(), origem.y(), tamanho.getLado()) && cabe(entrada, origem.x(), origem.y(), true)) {
            entrada.posicao = origem;
            return;
        }
        Posicao livre = procurarEspacoLivre(entrada, origem.x(), origem.y());
        if (livre == null) {
            entrada.tamanho = anterior;
            throw new IllegalStateException("Não há espaço livre para uma criatura desse tamanho.");
        }
        entrada.posicao = livre;
    }

    private void exigirJogadorNoProprioTurno(Entrada entrada, Long autorId) {
        if (entrada.tipo != TipoEntrada.JOGADOR || !entrada.controladorId.equals(autorId)) {
            throw new IllegalStateException("Você só pode mover o seu próprio token.");
        }
        if (!emAndamento()) {
            throw new IllegalStateException("Aguarde todos rolarem a iniciativa para mover o seu token.");
        }
        if (!entrada.id.equals(idDoTurno())) {
            throw new IllegalStateException("Você só pode mover o seu token no seu turno.");
        }
    }

    private boolean dentroDaArena(int x, int y, int lado) {
        return x >= 0 && y >= 0 && x + lado <= larguraDaArena && y + lado <= alturaDaArena;
    }

    private boolean cabe(Entrada entrada, int x, int y, boolean consideraOcultos) {
        return entradas.values().stream()
                .filter(outra -> outra != entrada)
                .filter(outra -> consideraOcultos || !escondidaDosJogadores(outra))
                .noneMatch(outra -> outra.sobrepoe(x, y, entrada.lado()));
    }

    private void realocarQuemNaoCabe() {
        for (Entrada entrada : entradas.values()) {
            Posicao posicao = entrada.posicao;
            if (posicao == null) {
                continue;
            }
            if (!dentroDaArena(posicao.x(), posicao.y(), entrada.lado()) || !cabe(entrada, posicao.x(), posicao.y(), true)) {
                entrada.posicao = espacoLivreMaisProximo(entrada, posicao.x(), posicao.y());
            }
        }
    }

    private Posicao espacoLivreMaisProximo(Entrada entrada, int x, int y) {
        Posicao livre = procurarEspacoLivre(entrada, x, y);
        if (livre == null) {
            throw new IllegalStateException("Não há espaço livre na Arena para " + entrada.nomePersonagem
                    + ". Aumente a Arena.");
        }
        return livre;
    }

    private Posicao procurarEspacoLivre(Entrada entrada, int x, int y) {
        int lado = entrada.lado();
        int origemX = Math.max(0, Math.min(x, larguraDaArena - lado));
        int origemY = Math.max(0, Math.min(y, alturaDaArena - lado));
        int alcance = Math.max(larguraDaArena, alturaDaArena);
        for (int distancia = 0; distancia <= alcance; distancia++) {
            for (int dy = -distancia; dy <= distancia; dy++) {
                for (int dx = -distancia; dx <= distancia; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != distancia) {
                        continue;
                    }
                    int candidatoX = origemX + dx;
                    int candidatoY = origemY + dy;
                    if (dentroDaArena(candidatoX, candidatoY, lado) && cabe(entrada, candidatoX, candidatoY, true)) {
                        return new Posicao(candidatoX, candidatoY);
                    }
                }
            }
        }
        return null;
    }

    private void posicionarAutomaticamente(Entrada entrada) {
        int lado = entrada.lado();
        boolean daDireita = entrada.tipo == TipoEntrada.MONSTRO;
        for (int coluna = 0; coluna + lado <= larguraDaArena; coluna++) {
            int x = daDireita ? larguraDaArena - lado - coluna : coluna;
            for (int y = 0; y + lado <= alturaDaArena; y++) {
                if (cabe(entrada, x, y, true)) {
                    entrada.posicao = new Posicao(x, y);
                    return;
                }
            }
        }
        throw new IllegalStateException("Não há espaço livre na Arena para " + entrada.nomePersonagem
                + ". Aumente a Arena.");
    }

    void exigirAguardandoRolagem(String entradaId) {
        Entrada entrada = entrada(entradaId);
        if (entrada.aguardandoFimDoTurno) {
            throw new IllegalStateException("Aguarde o fim do turno atual para rolar a iniciativa.");
        }
        if (!entrada.aguardandoRolagem()) {
            throw new IllegalStateException(
                    "Você já rolou a iniciativa. Peça ao mestre para liberar uma nova rolagem.");
        }
    }

    void registrarIniciativa(String entradaId, Iniciativa iniciativa) {
        exigirAguardandoRolagem(entradaId);
        Entrada entrada = entrada(entradaId);
        entrada.iniciativa = iniciativa;
        entrada.rerolagemLiberada = false;
        reordenar();
    }

    void liberarRerolagem(List<String> entradaIds) {
        if (!emAndamento()) {
            throw new IllegalStateException("A rolagem só pode ser liberada depois que todos rolarem a iniciativa.");
        }
        List<Entrada> escolhidas = entradaIds.stream().map(this::entrada).toList();
        escolhidas.forEach(entrada -> entrada.rerolagemLiberada = true);
    }

    void passarTurno() {
        if (!emAndamento()) {
            throw new IllegalStateException("O combate só começa depois que todos rolarem a iniciativa.");
        }
        indiceDoTurno++;
        if (indiceDoTurno >= ordem.size()) {
            indiceDoTurno = 0;
            rodada++;
        }
        comecarTurnoAtual();
    }

    private void comecarTurnoAtual() {
        entradas.values().forEach(entrada -> {
            entrada.aguardandoFimDoTurno = false;
            entrada.reacaoAberta = null;
        });
        entradas.get(ordem.get(indiceDoTurno)).reacaoUsada = false;
    }

    void removerJogador(Long jogadorId) {
        remover(idDoJogador(jogadorId));
    }

    void removerDoCombate(String entradaId) {
        Entrada entrada = entrada(entradaId);
        if (entrada.tipo != TipoEntrada.MONSTRO) {
            throw new IllegalStateException("O mestre só tira do combate os monstros, NPCs e chefes.");
        }
        boolean eraDaVez = entradaId.equals(idDoTurno());
        remover(entradaId);
        if (eraDaVez && emAndamento()) {
            comecarTurnoAtual();
        }
    }

    void remover(String entradaId) {
        if (entradas.remove(entradaId) == null || semJogadores()) {
            return;
        }
        if (!emAndamento()) {
            reordenar();
            return;
        }
        int posicao = ordem.indexOf(entradaId);
        if (posicao < 0) {
            return;
        }
        List<String> restantes = new ArrayList<>(ordem);
        restantes.remove(entradaId);
        ordem = List.copyOf(restantes);
        if (ordem.isEmpty()) {
            fase = Fase.INICIATIVA;
            indiceDoTurno = 0;
            entradas.values().forEach(restante -> restante.aguardandoFimDoTurno = false);
            return;
        }
        if (posicao < indiceDoTurno) {
            indiceDoTurno--;
        } else if (indiceDoTurno >= ordem.size()) {
            indiceDoTurno = 0;
            rodada++;
        }
    }

    private void reordenar() {
        if (!emAndamento() && entradas.values().stream().anyMatch(entrada -> entrada.iniciativa == null)) {
            return;
        }
        String atual = idDoTurno();
        ordem = entradas.values().stream()
                .filter(entrada -> entrada.iniciativa != null)
                .sorted(Comparator.comparingInt((Entrada entrada) -> entrada.iniciativa.total()).reversed()
                        .thenComparing(Comparator.comparingInt((Entrada entrada) -> entrada.modificadorDestreza)
                                .reversed()))
                .map(Entrada::getId)
                .toList();
        fase = Fase.EM_ANDAMENTO;
        indiceDoTurno = atual == null ? 0 : ordem.indexOf(atual);
    }
}
