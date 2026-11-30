package com.arcana.backend;

import com.arcana.backend.character.model.Personagem;
import com.arcana.backend.character.model.TipoJogador;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.RegrasDePapel;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class RegrasDePapelTest {

    private final RegrasDePapel regras = new RegrasDePapel();

    private static Usuario comPapelAtivo(PapelUsuario papel) {
        return new Usuario("conta", "conta@arcana.com", "hash", papel);
    }

    private static Personagem ficha(TipoJogador kind) {
        Personagem personagem = new Personagem();
        personagem.setKind(kind);
        return personagem;
    }

    @Test
    void deveComecarComOPapelAtivoIgualAoPapelDaConta() {
        assertEquals(PapelUsuario.MESTRE, comPapelAtivo(PapelUsuario.MESTRE).getPapelAtivo());
        assertEquals(PapelUsuario.JOGADOR, new Usuario("nova", "nova@arcana.com", "hash").getPapelAtivo());
    }

    @Test
    void deveRefletirOPapelAtivoNasAutoridadesDoSpringSecurity() {
        Usuario usuario = comPapelAtivo(PapelUsuario.JOGADOR);
        usuario.setPapelAtivo(PapelUsuario.MESTRE);

        assertEquals(Set.of("ROLE_USER", "ROLE_MESTRE"), usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet()));
    }

    @Test
    void deveDecidirPeloPapelAtivoENaoPeloPapelDeOrigemDaConta() {
        Usuario contaDeMestreComoJogador = comPapelAtivo(PapelUsuario.MESTRE);
        contaDeMestreComoJogador.setPapelAtivo(PapelUsuario.JOGADOR);

        assertDoesNotThrow(() -> regras.exigirEntrarEmMesaComoJogador(contaDeMestreComoJogador));
        assertThrows(AccessDeniedException.class, () -> regras.exigirCriarMesa(contaDeMestreComoJogador));
    }

    @Test
    void devePermitirCriarMesaApenasComOPapelMestre() {
        assertDoesNotThrow(() -> regras.exigirCriarMesa(comPapelAtivo(PapelUsuario.MESTRE)));
        assertThrows(AccessDeniedException.class, () -> regras.exigirCriarMesa(comPapelAtivo(PapelUsuario.JOGADOR)));
    }

    @Test
    void devePermitirEntrarEmMesaComoJogadorApenasComOPapelJogador() {
        assertDoesNotThrow(() -> regras.exigirEntrarEmMesaComoJogador(comPapelAtivo(PapelUsuario.JOGADOR)));
        assertThrows(AccessDeniedException.class,
                () -> regras.exigirEntrarEmMesaComoJogador(comPapelAtivo(PapelUsuario.MESTRE)));
    }

    @Test
    void devePermitirReceberConviteDeMesaApenasComOPapelJogador() {
        assertDoesNotThrow(() -> regras.exigirReceberConviteDeMesa(comPapelAtivo(PapelUsuario.JOGADOR)));
        assertThrows(RegraDeNegocioException.class,
                () -> regras.exigirReceberConviteDeMesa(comPapelAtivo(PapelUsuario.MESTRE)));
    }

    @Test
    void deveLimitarOTipoDeFichaAoPapel() {
        Usuario mestre = comPapelAtivo(PapelUsuario.MESTRE);
        Usuario jogador = comPapelAtivo(PapelUsuario.JOGADOR);

        assertDoesNotThrow(() -> regras.exigirTipoDeFichaDoPapel(jogador, TipoJogador.PLAYER));
        assertThrows(AccessDeniedException.class, () -> regras.exigirTipoDeFichaDoPapel(mestre, TipoJogador.PLAYER));
        for (TipoJogador kind : EnumSet.complementOf(EnumSet.of(TipoJogador.PLAYER))) {
            assertDoesNotThrow(() -> regras.exigirTipoDeFichaDoPapel(mestre, kind));
            assertThrows(AccessDeniedException.class, () -> regras.exigirTipoDeFichaDoPapel(jogador, kind));
        }
    }

    @Test
    void deveImpedirApenasOJogadorDeCriarFichaDuranteUmaSessaoDeMesa() {
        Usuario jogador = comPapelAtivo(PapelUsuario.JOGADOR);
        Usuario mestre = comPapelAtivo(PapelUsuario.MESTRE);

        assertThrows(RegraDeNegocioException.class, () -> regras.exigirCriarFichaNoMomento(jogador, true));
        assertDoesNotThrow(() -> regras.exigirCriarFichaNoMomento(jogador, false));
        assertDoesNotThrow(() -> regras.exigirCriarFichaNoMomento(mestre, true));
    }

    @Test
    void deveExigirFichaDeJogadorParaOJogadorEFichaQueNaoSejaDeJogadorParaOMestreNaMesa() {
        assertDoesNotThrow(() -> regras.exigirFichaDeJogadorNaMesa(ficha(TipoJogador.PLAYER)));
        assertDoesNotThrow(() -> regras.exigirFichaDoMestreNaMesa(ficha(TipoJogador.MONSTER)));
        for (TipoJogador kind : EnumSet.complementOf(EnumSet.of(TipoJogador.PLAYER))) {
            assertThrows(IllegalArgumentException.class, () -> regras.exigirFichaDeJogadorNaMesa(ficha(kind)));
        }
        assertThrows(IllegalArgumentException.class, () -> regras.exigirFichaDoMestreNaMesa(ficha(TipoJogador.PLAYER)));
    }
}
