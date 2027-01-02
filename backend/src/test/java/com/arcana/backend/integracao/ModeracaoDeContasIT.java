package com.arcana.backend.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ModeracaoDeContasIT extends IntegracaoTest {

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

    private String usuarioNoPainel(Long id) {
        return "/api/painel/usuarios/" + id;
    }

    @Test
    void deveSuspenderDerrubarASessaoEReativarAConta() throws Exception {
        String root = entrarComo("raiz_teste_a");
        Conta alvo = registrar("JOGADOR");

        getComo(alvo.token(), "/api/tables").andExpect(status().isOk());
        postComo(root, usuarioNoPainel(alvo.id()) + "/suspensao", Map.of("motivo", "Spam no chat.", "dias", 3))
                .andExpect(status().isNoContent());

        getComo(alvo.token(), "/api/tables").andExpect(status().isUnauthorized());
        postComo(null, "/api/users/login", Map.of("username", alvo.username(), "password", "senha-secreta"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("Spam no chat.")));
        postComo(null, "/api/users/login", Map.of("username", alvo.username(), "password", "errada"))
                .andExpect(status().isUnauthorized());
        getComo(root, "/api/painel/usuarios?busca=" + alvo.username())
                .andExpect(jsonPath("$.itens[0].suspensa").value(true))
                .andExpect(jsonPath("$.itens[0].suspensaoMotivo").value("Spam no chat."));

        deleteComo(root, usuarioNoPainel(alvo.id()) + "/suspensao").andExpect(status().isNoContent());
        postComo(null, "/api/users/login", Map.of("username", alvo.username(), "password", "senha-secreta"))
                .andExpect(status().isOk());
        getComo(root, "/api/painel/auditoria")
                .andExpect(jsonPath("$.itens[0].acao").value("REATIVAR_CONTA"))
                .andExpect(jsonPath("$.itens[1].acao").value("SUSPENDER_CONTA"));
    }

    @Test
    void deveExcluirAContaApenasComConfirmacaoDoUsername() throws Exception {
        String root = entrarComo("raiz_teste_a");
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);

        postComo(root, usuarioNoPainel(mestre.id()) + "/exclusao",
                Map.of("motivo", "Fraude.", "confirmacao", "outro-nome"))
                .andExpect(status().isBadRequest());
        postComo(root, usuarioNoPainel(mestre.id()) + "/exclusao",
                Map.of("motivo", "Fraude.", "confirmacao", mestre.username()))
                .andExpect(status().isNoContent());

        getComo(mestre.token(), "/api/tables").andExpect(status().isUnauthorized());
        Integer mesas = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM mesas WHERE id = ?", Integer.class, mesaId);
        assertEquals(0, mesas);
        getComo(root, "/api/painel/auditoria")
                .andExpect(jsonPath("$.itens[0].acao").value("EXCLUIR_CONTA"))
                .andExpect(jsonPath("$.itens[0].alvoDescricao").value(mestre.username()));
    }

    @Test
    void deveProtegerContasRootENegarModeracaoAQuemNaoEhRoot() throws Exception {
        String root = entrarComo("raiz_teste_a");
        entrarComo("raiz_teste_b");
        Long outroRootId = corpo(getComo(root, "/api/painel/usuarios?busca=raiz_teste_b"))
                .get("itens").get(0).get("id").asLong();
        Conta comum = registrar("JOGADOR");
        Conta vitima = registrar("JOGADOR");

        postComo(root, usuarioNoPainel(outroRootId) + "/suspensao", Map.of("motivo", "teste"))
                .andExpect(status().isConflict());
        postComo(comum.token(), usuarioNoPainel(vitima.id()) + "/suspensao", Map.of("motivo", "teste"))
                .andExpect(status().isNotFound());
        postComo(comum.token(), usuarioNoPainel(vitima.id()) + "/exclusao",
                Map.of("motivo", "teste", "confirmacao", vitima.username()))
                .andExpect(status().isNotFound());
        postComo(root, usuarioNoPainel(vitima.id()) + "/suspensao", Map.of("motivo", " "))
                .andExpect(status().isBadRequest());
        postComo(root, usuarioNoPainel(vitima.id()) + "/suspensao", Map.of("motivo", "ok", "dias", 0))
                .andExpect(status().isBadRequest());
        getComo(vitima.token(), "/api/tables").andExpect(status().isOk());
    }
}
