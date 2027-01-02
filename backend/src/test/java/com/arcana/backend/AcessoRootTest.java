package com.arcana.backend;

import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.AcessoRoot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AcessoRootTest {

    private static Usuario usuario(String username) {
        return new Usuario(username, username + "@arcana.test", "hash");
    }

    @Test
    void deveReconhecerOsUsuariosListadosComoRootIgnorandoEspacos() {
        AcessoRoot acesso = new AcessoRoot(" guardiao , vigia ");

        assertTrue(acesso.ehRoot(usuario("guardiao")));
        assertTrue(acesso.ehRoot(usuario("vigia")));
        assertDoesNotThrow(() -> acesso.exigirRoot(usuario("vigia")));
    }

    @Test
    void deveExigirOUsernameExatoComMaiusculasEMinusculas() {
        AcessoRoot acesso = new AcessoRoot("guardiao");

        assertFalse(acesso.ehRoot(usuario("Guardiao")));
        assertFalse(acesso.ehRoot(usuario("guardiao2")));
    }

    @Test
    void deveEsconderOAcessoDeQuemNaoEhRootComoRecursoInexistente() {
        AcessoRoot acesso = new AcessoRoot("guardiao");

        assertThrows(RecursoNaoEncontradoException.class, () -> acesso.exigirRoot(usuario("aventureiro")));
        assertThrows(RecursoNaoEncontradoException.class, () -> acesso.exigirRoot(null));
    }

    @Test
    void naoDeveTerNenhumRootQuandoAListaEstaVazia() {
        AcessoRoot acesso = new AcessoRoot(" , ");

        assertFalse(acesso.ehRoot(usuario("")));
        assertFalse(acesso.ehRoot(usuario("guardiao")));
    }
}
