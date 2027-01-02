package com.arcana.backend.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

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
}
