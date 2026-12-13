package com.arcana.backend.chat.sessao;

import com.arcana.backend.table.AcessoMesaDto;
import com.arcana.backend.table.SessoesAtivasDeMesa;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

@Component
public class GerenciadorMesasAtivas implements SessoesAtivasDeMesa {

    public record Entrada(MesaAtiva mesa, boolean primeiraConexaoDoUsuario, boolean mesaNova) {}

    public record Saida(MesaAtiva mesa, AcessoMesaDto acesso, boolean usuarioAindaConectado, boolean mesaEncerrada) {}

    private final Map<Long, MesaAtiva> mesas = new ConcurrentHashMap<>();
    private final ApplicationEventPublisher eventPublisher;

    public GerenciadorMesasAtivas() {
        this(evento -> {});
    }

    @Autowired
    public GerenciadorMesasAtivas(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public Entrada entrar(AcessoMesaDto acesso, String sessionId, WebSocketSession sessao) {
        boolean[] primeira = new boolean[1];
        boolean[] nova = new boolean[1];
        MesaAtiva mesa = mesas.compute(acesso.mesaId(), (id, existente) -> {
            nova[0] = existente == null;
            MesaAtiva ativa = existente != null ? existente : new MesaAtiva(id, acesso.statusMesa());
            primeira[0] = ativa.adicionarConexao(sessionId, sessao, acesso);
            return ativa;
        });
        anunciarUsuarios(List.of(acesso.userId()));
        return new Entrada(mesa, primeira[0], nova[0]);
    }

    public Optional<Saida> sair(Long mesaId, String sessionId) {
        Optional<Saida> saida = removerSessao(mesaId, sessionId);
        saida.ifPresent(s -> anunciarUsuarios(List.of(s.acesso().userId())));
        return saida;
    }

    private void anunciarUsuarios(Collection<Long> usuarioIds) {
        if (!usuarioIds.isEmpty()) {
            eventPublisher.publishEvent(new UsuariosEmMesaAlteradosEvent(Set.copyOf(usuarioIds)));
        }
    }

    private Optional<Saida> removerSessao(Long mesaId, String sessionId) {
        Saida[] saida = new Saida[1];
        mesas.computeIfPresent(mesaId, (id, mesa) -> {
            mesa.removerConexao(sessionId).ifPresent(conexao -> {
                AcessoMesaDto acesso = conexao.acesso();
                saida[0] = new Saida(mesa, acesso, mesa.usuarioConectado(acesso.userId()), mesa.vazia());
            });
            if (mesa.vazia()) {
                mesa.cancelarEncerramento();
                return null;
            }
            return mesa;
        });
        return Optional.ofNullable(saida[0]);
    }

    public List<WebSocketSession> desconectarUsuario(Long mesaId, Long userId) {
        List<WebSocketSession> removidas = new ArrayList<>();
        mesas.computeIfPresent(mesaId, (id, mesa) -> {
            removidas.addAll(mesa.removerConexoesDoUsuario(userId));
            if (mesa.vazia()) {
                mesa.cancelarEncerramento();
                return null;
            }
            return mesa;
        });
        if (!removidas.isEmpty()) {
            anunciarUsuarios(List.of(userId));
        }
        return removidas;
    }

    public Optional<MesaAtiva> encerrar(Long mesaId) {
        return encerrarSe(mesaId, mesa -> true);
    }

    public Optional<MesaAtiva> encerrarSe(Long mesaId, Predicate<MesaAtiva> condicao) {
        MesaAtiva[] encerrada = new MesaAtiva[1];
        mesas.computeIfPresent(mesaId, (id, mesa) -> {
            if (!condicao.test(mesa)) {
                return mesa;
            }
            mesa.cancelarEncerramento();
            encerrada[0] = mesa;
            return null;
        });
        if (encerrada[0] != null) {
            anunciarUsuarios(encerrada[0].conexoes().stream().map(conexao -> conexao.acesso().userId()).toList());
        }
        return Optional.ofNullable(encerrada[0]);
    }

    public List<MesaAtiva> renomearUsuario(Long userId, String novoNome) {
        return mesas.values().stream()
                .filter(mesa -> mesa.renomearUsuario(userId, novoNome))
                .toList();
    }

    public List<MesaAtiva> ativas() {
        return List.copyOf(mesas.values());
    }

    public Optional<MesaAtiva> buscar(Long mesaId) {
        return Optional.ofNullable(mesas.get(mesaId));
    }

    @Override
    public boolean usuarioEmSessao(Long userId) {
        return mesas.values().stream().anyMatch(mesa -> mesa.usuarioConectado(userId));
    }

    @Override
    public boolean possuiSessaoAtiva(Long mesaId) {
        return mesas.containsKey(mesaId);
    }
}
