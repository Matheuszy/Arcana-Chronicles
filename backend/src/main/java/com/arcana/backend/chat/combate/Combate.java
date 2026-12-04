package com.arcana.backend.chat.combate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

        public boolean aguardandoRolagem() {
            return iniciativa == null || rerolagemLiberada;
        }
    }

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
        return combate;
    }

    public RetratoDoCombate retrato() {
        List<RetratoDoCombate.Entrada> salvas = entradas.values().stream()
                .map(entrada -> new RetratoDoCombate.Entrada(entrada.id, posicaoNaOrdem(entrada.id), entrada.tipo,
                        entrada.controladorId, entrada.personagemId, entrada.grupo, entrada.nomeJogador,
                        entrada.nomePersonagem, entrada.modificadorDestreza, entrada.bonusIniciativa,
                        entrada.iniciativa, entrada.rerolagemLiberada, entrada.aguardandoFimDoTurno, entrada.oculto,
                        entrada.reacaoUsada, entrada.reacaoAberta))
                .toList();
        return new RetratoDoCombate(id, nome, mestreId, criadoEm, fase, rodada, indiceDoTurno, monstrosAdicionados,
                salvas);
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
        return emAndamento() && entradas.get(ordem.get(indiceDoTurno)).oculto;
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
        String entradaId = idDoJogador(jogadorId);
        if (entradas.containsKey(entradaId)) {
            throw new IllegalStateException(nomePersonagem + " já está neste combate.");
        }
        adicionar(new Entrada(entradaId, TipoEntrada.JOGADOR, jogadorId, null, null, nomeJogador,
                nomePersonagem, modificadorDestreza, bonusIniciativa));
    }

    void adicionarMonstro(Long personagemId, String grupo, String nomeMonstro, String nomeMestre,
                          int modificadorDestreza, int bonusIniciativa) {
        adicionarMonstro(personagemId, grupo, nomeMonstro, nomeMestre, modificadorDestreza, bonusIniciativa, false);
    }

    void adicionarMonstro(Long personagemId, String grupo, String nomeMonstro, String nomeMestre,
                          int modificadorDestreza, int bonusIniciativa, boolean oculto) {
        String entradaId = PREFIXO_MONSTRO + (++monstrosAdicionados);
        Entrada monstro = new Entrada(entradaId, TipoEntrada.MONSTRO, mestreId, personagemId, grupo,
                nomeMestre, nomeMonstro, modificadorDestreza, bonusIniciativa);
        monstro.oculto = oculto;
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
        return escolhidas.stream().map(Entrada::getNomePersonagem).toList();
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
        entradas.put(entrada.id, entrada);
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
        entradas.values().forEach(entrada -> {
            entrada.aguardandoFimDoTurno = false;
            entrada.reacaoAberta = null;
        });
        entradas.get(ordem.get(indiceDoTurno)).reacaoUsada = false;
    }

    void removerJogador(Long jogadorId) {
        remover(idDoJogador(jogadorId));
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
