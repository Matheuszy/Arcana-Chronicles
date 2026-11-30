package com.arcana.backend.user.service;

import com.arcana.backend.character.model.Personagem;
import com.arcana.backend.character.model.TipoJogador;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
public class RegrasDePapel {

    public void exigirCriarMesa(Usuario usuario) {
        if (!ehMestre(usuario)) {
            throw new AccessDeniedException("Apenas contas de mestre podem criar mesas.");
        }
    }

    public void exigirEntrarEmMesaComoJogador(Usuario usuario) {
        if (!ehJogador(usuario)) {
            throw new AccessDeniedException("Contas de mestre não entram em mesas como jogador.");
        }
    }

    public void exigirReceberConviteDeMesa(Usuario convidado) {
        if (!ehJogador(convidado)) {
            throw new RegraDeNegocioException("Contas de mestre não entram em mesas como jogador.");
        }
    }

    public void exigirTipoDeFichaDoPapel(Usuario usuario, TipoJogador kind) {
        boolean fichaDeJogador = kind == TipoJogador.PLAYER;
        if (ehMestre(usuario) && fichaDeJogador) {
            throw new AccessDeniedException("Contas de mestre só criam NPCs, monstros e chefes.");
        }
        if (ehJogador(usuario) && !fichaDeJogador) {
            throw new AccessDeniedException("Contas de jogador só criam personagens do tipo jogador.");
        }
    }

    public void exigirCriarFichaNoMomento(Usuario usuario, boolean emSessaoDeMesa) {
        if (ehJogador(usuario) && emSessaoDeMesa) {
            throw new RegraDeNegocioException("Jogadores não podem criar fichas durante uma mesa. Saia da mesa para criar.");
        }
    }

    public void exigirFichaDeJogadorNaMesa(Personagem personagem) {
        if (personagem.getKind() != TipoJogador.PLAYER) {
            throw new IllegalArgumentException("Apenas personagens do tipo jogador podem entrar na mesa.");
        }
    }

    public void exigirFichaDoMestreNaMesa(Personagem personagem) {
        if (personagem.getKind() == TipoJogador.PLAYER) {
            throw new IllegalArgumentException("Apenas NPCs podem ser associados à mesa como NPC.");
        }
    }

    private boolean ehMestre(Usuario usuario) {
        return usuario.getPapelAtivo() == PapelUsuario.MESTRE;
    }

    private boolean ehJogador(Usuario usuario) {
        return usuario.getPapelAtivo() == PapelUsuario.JOGADOR;
    }
}
