package com.arcana.backend.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PainelIT extends IntegracaoTest {

    private static final String ACESSO = "/api/painel/acesso";

    private String entrarComo(String username) throws Exception {
        postComo(null, "/api/users/register", Map.of(
                "username", username,
                "email", username + "@arcana.test",
                "password", "senha-secreta"));
        JsonNode login = corpo(postComo(null, "/api/users/login", Map.of(
                "username", username, "password", "senha-secreta"))
                .andExpect(status().isOk()));
        return login.get("token").asText();
    }

    @Test
    void deveLiberarOPainelApenasParaOsUsuariosRoot() throws Exception {
        getComo(entrarComo("raiz_teste_a"), ACESSO).andExpect(status().isNoContent());
        getComo(entrarComo("raiz_teste_b"), ACESSO).andExpect(status().isNoContent());
    }

    @Test
    void deveResponderComoInexistenteParaQuemNaoEhRoot() throws Exception {
        getComo(registrar("JOGADOR").token(), ACESSO).andExpect(status().isNotFound());
        getComo(registrar("MESTRE").token(), ACESSO).andExpect(status().isNotFound());
        getComo(null, ACESSO).andExpect(status().isUnauthorized());
    }

    @Test
    void deveMostrarNumerosEUsuariosApenasParaRoot() throws Exception {
        String root = entrarComo("raiz_teste_a");
        Conta jogador = registrar("JOGADOR");

        getComo(root, "/api/painel/numeros")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsuarios").isNumber())
                .andExpect(jsonPath("$.cadastrosUltimos7Dias").isNumber());
        getComo(root, "/api/painel/usuarios?busca=" + jogador.username())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens[0].username").value(jogador.username()))
                .andExpect(jsonPath("$.itens[0].root").value(false))
                .andExpect(jsonPath("$.itens[0].criadoEm").isNotEmpty());
        getComo(root, "/api/painel/usuarios?busca=raiz_teste_")
                .andExpect(jsonPath("$.itens[0].root").value(true));
        getComo(root, "/api/painel/usuarios?busca=%25").andExpect(jsonPath("$.total").value(0));
        getComo(root, "/api/painel/auditoria").andExpect(status().isOk());

        getComo(jogador.token(), "/api/painel/numeros").andExpect(status().isNotFound());
        getComo(jogador.token(), "/api/painel/usuarios").andExpect(status().isNotFound());
        getComo(jogador.token(), "/api/painel/auditoria").andExpect(status().isNotFound());
        getComo(null, "/api/painel/numeros").andExpect(status().isUnauthorized());
    }
}
