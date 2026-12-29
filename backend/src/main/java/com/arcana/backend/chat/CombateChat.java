package com.arcana.backend.chat;

import com.arcana.backend.character.model.NivelDeCarga;
import com.arcana.backend.chat.combate.AdicaoAoCombate;
import com.arcana.backend.chat.combate.ArmazemDeCombates;
import com.arcana.backend.chat.combate.ComandoCombate;
import com.arcana.backend.chat.combate.Combate;
import com.arcana.backend.chat.combate.CombateDaMesa;
import com.arcana.backend.chat.combate.CombateDto;
import com.arcana.backend.chat.combate.CombateService;
import com.arcana.backend.chat.combate.CombatesDaMesaDto;
import com.arcana.backend.chat.combate.EntradaNoCombateDto;
import com.arcana.backend.chat.combate.FotosDosTokens;
import com.arcana.backend.chat.combate.MarcacaoNaArena;
import com.arcana.backend.chat.combate.MedicaoNaArena;
import com.arcana.backend.chat.combate.ReacaoDeclarada;
import com.arcana.backend.chat.combate.RetratoDoCombate;
import com.arcana.backend.chat.model.Canal;
import com.arcana.backend.chat.model.ChatMessage;
import com.arcana.backend.chat.sessao.MesaAtiva;
import com.arcana.backend.table.AcessoMesaDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
public class CombateChat {

    public static final Set<ChatMessage.Type> COMANDOS = EnumSet.of(
            ChatMessage.Type.COMBATE_INICIAR,
            ChatMessage.Type.COMBATE_ROLAR,
            ChatMessage.Type.COMBATE_ROLAR_MONSTROS,
            ChatMessage.Type.COMBATE_LIBERAR_REROLL,
            ChatMessage.Type.COMBATE_PASSAR_TURNO,
            ChatMessage.Type.COMBATE_ENCERRAR,
            ChatMessage.Type.COMBATE_ADICIONAR,
            ChatMessage.Type.COMBATE_REVELAR,
            ChatMessage.Type.COMBATE_REAGIR,
            ChatMessage.Type.COMBATE_ENCERRAR_REACAO,
            ChatMessage.Type.COMBATE_REMOVER,
            ChatMessage.Type.ARENA_MOVER,
            ChatMessage.Type.ARENA_CONFIGURAR,
            ChatMessage.Type.ARENA_TAMANHO,
            ChatMessage.Type.ARENA_MARCAR,
            ChatMessage.Type.ARENA_MEDIR,
            ChatMessage.Type.ARENA_VIDA,
            ChatMessage.Type.ARENA_EFEITOS,
            ChatMessage.Type.ARENA_MOSTRAR_MAPA);

    private static final Logger log = LoggerFactory.getLogger(CombateChat.class);

    private final CombateService combateService;
    private final ObjectMapper objectMapper;
    private final ArmazemDeCombates armazem;
    private final FotosDosTokens fotosDosTokens;

    public CombateChat(CombateService combateService, ObjectMapper objectMapper) {
        this(combateService, objectMapper, ArmazemDeCombates.NENHUM, FotosDosTokens.NENHUMA);
    }

    @Autowired
    public CombateChat(CombateService combateService, ObjectMapper objectMapper, ArmazemDeCombates armazem,
                       FotosDosTokens fotosDosTokens) {
        this.combateService = combateService;
        this.objectMapper = objectMapper;
        this.armazem = armazem;
        this.fotosDosTokens = fotosDosTokens;
    }

    public void executar(MesaAtiva mesa, AcessoMesaDto acesso, ChatMessage mensagem) {
        ComandoCombate comando = mensagem.getComandoCombate() == null
                ? ComandoCombate.vazio()
                : mensagem.getComandoCombate();
        if (mensagem.getType() == ChatMessage.Type.ARENA_MEDIR) {
            publicarRegua(mesa, combateService.medir(mesa, acesso, comando.combateId(), comando.x(), comando.y(),
                    comando.xDestino(), comando.yDestino()));
            return;
        }
        List<CombateDto> antes = combateService.estados(mesa);
        AdicaoAoCombate adicao = null;
        ReacaoDeclarada reacao = null;
        MarcacaoNaArena marcacao = null;

        switch (mensagem.getType()) {
            case COMBATE_INICIAR -> combateService.iniciar(mesa, acesso, comando.nome(), comando.jogadores(),
                    comando.monstros());
            case COMBATE_ROLAR -> combateService.rolarIniciativa(mesa, acesso, comando.modo());
            case COMBATE_ROLAR_MONSTROS -> combateService.rolarIniciativaDosMonstros(mesa, acesso,
                    comando.combateId(), comando.entradas(), comando.modo());
            case COMBATE_LIBERAR_REROLL -> combateService.liberarRerolagem(mesa, acesso, comando.combateId(),
                    comando.entradas());
            case COMBATE_PASSAR_TURNO -> combateService.passarTurno(mesa, acesso, comando.combateId());
            case COMBATE_ENCERRAR -> combateService.encerrar(mesa, acesso, comando.combateId());
            case COMBATE_ADICIONAR -> adicao = combateService.adicionar(mesa, acesso, comando.combateId(),
                    comando.jogadores(), comando.monstros());
            case COMBATE_REVELAR -> adicao = new AdicaoAoCombate(combateService.revelar(mesa, acesso,
                    comando.combateId(), comando.entradas()), Set.of());
            case COMBATE_REAGIR -> reacao = combateService.reagir(mesa, acesso, comando.combateId(),
                    comando.entradaId(), comando.tipoReacao(), comando.descricao());
            case COMBATE_ENCERRAR_REACAO -> combateService.encerrarReacao(mesa, acesso, comando.combateId(),
                    comando.entradaId());
            case COMBATE_REMOVER -> combateService.removerDoCombate(mesa, acesso, comando.combateId(),
                    comando.entradaId());
            case ARENA_MOVER -> combateService.moverToken(mesa, acesso, comando.combateId(), comando.entradaId(),
                    comando.x(), comando.y());
            case ARENA_CONFIGURAR -> {
                if (comando.quadradoPx() != null) {
                    combateService.calibrarGrade(mesa, acesso, comando.combateId(), comando.quadradoPx(),
                            comando.deslocamentoXPx(), comando.deslocamentoYPx(), comando.linhasVisiveis(),
                            comando.metrosPorQuadrado());
                } else {
                    combateService.configurarArena(mesa, acesso, comando.combateId(), comando.largura(),
                            comando.altura(), comando.metrosPorQuadrado());
                }
            }
            case ARENA_TAMANHO -> combateService.mudarTamanho(mesa, acesso, comando.combateId(),
                    comando.entradaId(), comando.tamanho());
            case ARENA_VIDA -> combateService.ajustarVida(mesa, acesso, comando.combateId(), comando.entradaId(),
                    comando.vidaAtual(), comando.vidaVisivel());
            case ARENA_EFEITOS -> combateService.aplicarEfeitos(mesa, acesso, comando.combateId(),
                    comando.efeitosPintados());
            case ARENA_MOSTRAR_MAPA -> combateService.mostrarMapa(mesa, acesso, comando.combateId());
            case ARENA_MARCAR -> marcacao = combateService.marcar(mesa, acesso, comando.combateId(), comando.x(),
                    comando.y());
            default -> throw new IllegalArgumentException("Comando de combate desconhecido.");
        }

        persistir(mesa, antes);
        publicar(mesa, antes);
        if (adicao != null && !adicao.anuncio().nomes().isEmpty()) {
            anunciarEntrada(mesa, adicao);
        }
        if (reacao != null) {
            publicarReacao(mesa, acesso, reacao);
        }
        if (marcacao != null) {
            publicarMarcador(mesa, marcacao);
        }
    }

    public Optional<String> rotuloDaReacaoAberta(MesaAtiva mesa, Long userId) {
        return combateService.reacaoAbertaDe(mesa, userId)
                .map(reacao -> "Reação de " + reacao.nomePersonagem() + " · " + reacao.reacao().rotulo());
    }

    public void publicandoMudancas(MesaAtiva mesa, Runnable acao) {
        List<CombateDto> antes = combateService.estados(mesa);
        try {
            acao.run();
        } finally {
            persistir(mesa, antes);
            publicar(mesa, antes);
        }
    }

    public void retomar(MesaAtiva mesa) {
        List<RetratoDoCombate> salvos;
        try {
            salvos = armazem.daMesa(mesa.getMesaId());
        } catch (RuntimeException e) {
            log.error("Não foi possível carregar os combates salvos da mesa {}", mesa.getMesaId(), e);
            return;
        }
        if (salvos.isEmpty()) return;

        List<CombateDto> naMemoria = combateService.estados(mesa);
        List<CombateDto> comoEstavamSalvos = salvos.stream()
                .map(retrato -> CombateDto.de(Combate.restaurar(retrato)))
                .toList();
        mesa.combate().restaurar(combateService.combatesParaRetomar(mesa.getMesaId(), salvos));
        persistir(mesa, comoEstavamSalvos);
        publicar(mesa, naMemoria);
    }

    public void aoJogadorSairSemSessao(Long mesaId, Long jogadorId) {
        try {
            CombateDaMesa salvos = new CombateDaMesa();
            salvos.restaurar(armazem.daMesa(mesaId).stream().map(Combate::restaurar).toList());
            List<CombateDto> antes = salvos.estados();
            salvos.removerJogador(jogadorId);
            salvos.persistirAlteracoes(mesaId, antes, armazem);
        } catch (RuntimeException e) {
            log.error("Não foi possível tirar o jogador {} dos combates salvos da mesa {}", jogadorId, mesaId, e);
        }
    }

    public void atualizarVidaDaFicha(MesaAtiva mesa, Long personagemId, int atual, int maxima) {
        publicandoMudancas(mesa, () -> combateService.atualizarVidaDaFicha(mesa, personagemId, atual, maxima));
    }

    public void atualizarCargaDaFicha(MesaAtiva mesa, Long personagemId, NivelDeCarga nivel) {
        publicandoMudancas(mesa, () -> combateService.atualizarCargaDaFicha(mesa, personagemId, nivel));
    }

    public void esquecerCombatesDaMesa(Long mesaId) {
        try {
            armazem.apagarDaMesa(mesaId);
        } catch (RuntimeException e) {
            log.error("Não foi possível apagar os combates salvos da mesa {}", mesaId, e);
        }
    }

    public void sincronizar(MesaAtiva mesa, WebSocketSession sessao, AcessoMesaDto acesso) {
        CombatesDaMesaDto visao = combateService.visaoDo(mesa, acesso);
        enviar(sessao, eventoDosCombates(mesa, visao, fotosDosCombates(visao.completos())));
    }

    public void aoJogadorSair(MesaAtiva mesa, Long jogadorId) {
        List<CombateDto> antes = combateService.estados(mesa);
        combateService.aoJogadorSair(mesa, jogadorId);
        persistir(mesa, antes);
        publicar(mesa, antes);
    }

    public Set<String> combatesAtivos(MesaAtiva mesa) {
        return combateService.combatesAtivos(mesa);
    }

    public boolean podeRolarLivremente(MesaAtiva mesa, Long userId) {
        return combateService.podeRolarLivremente(mesa, userId);
    }

    private void persistir(MesaAtiva mesa, List<CombateDto> antes) {
        try {
            mesa.combate().persistirAlteracoes(mesa.getMesaId(), antes, armazem);
        } catch (RuntimeException e) {
            log.error("Não foi possível salvar os combates da mesa {}", mesa.getMesaId(), e);
        }
    }

    private void publicar(MesaAtiva mesa, List<CombateDto> antes) {
        List<CombateDto> depois = combateService.estados(mesa);
        if (antes.equals(depois)) return;

        Map<Long, LocalDateTime> fotos = fotosDosCombates(depois);
        for (MesaAtiva.Conexao conexao : mesa.conexoes()) {
            AcessoMesaDto acesso = conexao.acesso();
            boolean ehMestre = "MESTRE".equals(acesso.role());
            CombatesDaMesaDto visaoAnterior = CombatesDaMesaDto.visaoDo(antes, acesso.userId(), ehMestre);
            CombatesDaMesaDto visaoAtual = CombatesDaMesaDto.visaoDo(depois, acesso.userId(), ehMestre);
            if (!visaoAnterior.equals(visaoAtual)) {
                enviar(conexao.sessao(), eventoDosCombates(mesa, visaoAtual, fotos));
            }
        }
    }

    private void anunciarEntrada(MesaAtiva mesa, AdicaoAoCombate adicao) {
        ChatMessage evento = novoEvento(mesa, ChatMessage.Type.COMBATE_ENTRADA);
        evento.setEntradaNoCombate(adicao.anuncio());
        for (MesaAtiva.Conexao conexao : mesa.conexoes()) {
            if (!adicao.jogadoresQueEntraram().contains(conexao.acesso().userId())) {
                enviar(conexao.sessao(), evento);
            }
        }
    }

    private void publicarReacao(MesaAtiva mesa, AcessoMesaDto acesso, ReacaoDeclarada reacao) {
        ChatMessage mensagem = novoEvento(mesa, ChatMessage.Type.REACAO);
        mensagem.setAuthorId(String.valueOf(acesso.userId()));
        mensagem.setAuthorName(acesso.displayName());
        mensagem.setCanal(Canal.ROLAGENS);
        mensagem.setReacao(reacao.reacao().rotulo());
        mensagem.setContent(reacao.nomePersonagem() + " usa a reação: " + reacao.reacao().rotulo());
        mesa.registrar(mensagem);
        for (MesaAtiva.Conexao conexao : mesa.conexoes()) {
            enviar(conexao.sessao(), mensagem);
        }
    }

    private void publicarMarcador(MesaAtiva mesa, MarcacaoNaArena marcacao) {
        ChatMessage evento = novoEvento(mesa, ChatMessage.Type.ARENA_MARCADOR);
        evento.setMarcador(marcacao.marcador());
        for (MesaAtiva.Conexao conexao : mesa.conexoes()) {
            AcessoMesaDto acesso = conexao.acesso();
            if ("MESTRE".equals(acesso.role()) || marcacao.jogadores().contains(acesso.userId())) {
                enviar(conexao.sessao(), evento);
            }
        }
    }

    public void aoFecharConexao(MesaAtiva mesa, AcessoMesaDto acesso) {
        boolean ehMestre = "MESTRE".equals(acesso.role());
        for (CombateDto combate : combateService.estados(mesa)) {
            if (!ehMestre && !combate.temJogador(acesso.userId())) continue;
            try {
                publicarRegua(mesa, combateService.medir(mesa, acesso, combate.id(), null, null, null, null));
            } catch (RuntimeException e) {
                log.debug("Não foi possível apagar a régua de {} no combate {}", acesso.userId(), combate.id(), e);
            }
        }
    }

    private void publicarRegua(MesaAtiva mesa, MedicaoNaArena medicao) {
        ChatMessage evento = novoEvento(mesa, ChatMessage.Type.ARENA_REGUA);
        evento.setRegua(medicao.regua());
        Long autorId = medicao.regua().autorId();
        for (MesaAtiva.Conexao conexao : mesa.conexoes()) {
            AcessoMesaDto acesso = conexao.acesso();
            if (acesso.userId().equals(autorId)) continue;
            if ("MESTRE".equals(acesso.role()) || medicao.jogadores().contains(acesso.userId())) {
                enviar(conexao.sessao(), evento);
            }
        }
    }

    private Map<Long, LocalDateTime> fotosDosCombates(List<CombateDto> combates) {
        List<Long> personagens = combates.stream().flatMap(CombateDto::personagens).distinct().toList();
        if (personagens.isEmpty()) return Map.of();
        try {
            return fotosDosTokens.atualizacoes(personagens);
        } catch (RuntimeException e) {
            log.error("Não foi possível buscar as fotos dos tokens", e);
            return Map.of();
        }
    }

    private ChatMessage eventoDosCombates(MesaAtiva mesa, CombatesDaMesaDto visao, Map<Long, LocalDateTime> fotos) {
        ChatMessage evento = novoEvento(mesa, ChatMessage.Type.COMBATE);
        evento.setCombates(visao.comFotos(fotos));
        return evento;
    }

    private void enviar(WebSocketSession sessao, ChatMessage evento) {
        if (!sessao.isOpen()) return;
        try {
            sessao.sendMessage(new TextMessage(objectMapper.writeValueAsString(evento)));
        } catch (IOException | IllegalStateException ignored) {}
    }

    private ChatMessage novoEvento(MesaAtiva mesa, ChatMessage.Type tipo) {
        ChatMessage evento = new ChatMessage();
        evento.setId(UUID.randomUUID().toString());
        evento.setTableId(String.valueOf(mesa.getMesaId()));
        evento.setAuthorId("sistema");
        evento.setAuthorName("Sistema");
        evento.setType(tipo);
        evento.setCreatedAt(Instant.now().toString());
        return evento;
    }
}
