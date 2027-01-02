package com.arcana.backend.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ModeracaoDeMesasIT extends IntegracaoTest {

    private static final String MESAS = "/api/painel/mesas";

    private String entrarComoRoot() throws Exception {
        String username = "raiz_teste_a";
        postComo(null, "/api/users/register", Map.of(
                "username", username,
                "email", username + "@arcana.test",
                "password", "senha-secreta"));
        JsonNode login = corpo(postComo(null, "/api/users/login", Map.of(
                "username", username, "password", "senha-secreta"))
                .andExpect(status().isOk()));
        return login.get("token").asText();
    }

    private static byte[] capaPng() {
        byte[] conteudo = new byte[1024];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        System.arraycopy(assinatura, 0, conteudo, 0, assinatura.length);
        conteudo[11] = 13;
        System.arraycopy("IHDR".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 12, 4);
        conteudo[18] = 0x03;
        conteudo[19] = 0x20;
        conteudo[22] = 0x04;
        conteudo[23] = (byte) 0xB0;
        return conteudo;
    }

    private String nomeDaMesa(Long mesaId) {
        return jdbcTemplate.queryForObject("SELECT name FROM mesas WHERE id = ?", String.class, mesaId);
    }

    @Test
    void deveListarEncerrarERegistrarNaAuditoria() throws Exception {
        String root = entrarComoRoot();
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);

        getComo(root, MESAS + "?busca=" + nomeDaMesa(mesaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].id").value(mesaId))
                .andExpect(jsonPath("$.itens[0].jogadores").value(1))
                .andExpect(jsonPath("$.itens[0].sessaoAtiva").value(false));
        getComo(root, MESAS + "?busca=" + mestre.username()).andExpect(jsonPath("$.itens[0].id").value(mesaId));

        ClienteChat chatDoJogador = conectarAoChat(mesaId, jogador.conta().token());
        postComo(root, MESAS + "/" + mesaId + "/encerramento", Map.of("motivo", "Conteúdo proibido."))
                .andExpect(status().isNoContent());

        assertEquals("A equipe do Arcana encerrou esta mesa.",
                chatDoJogador.aguardar("SESSAO_ENCERRADA").get("content").asText());
        getComo(mestre.token(), "/api/tables/" + mesaId).andExpect(jsonPath("$.status").value("ENCERRADA"));
        postComo(root, MESAS + "/" + mesaId + "/encerramento", Map.of("motivo", "de novo"))
                .andExpect(status().isConflict());
        getComo(root, "/api/painel/auditoria")
                .andExpect(jsonPath("$.itens[0].acao").value("ENCERRAR_MESA"))
                .andExpect(jsonPath("$.itens[0].motivo").value("Conteúdo proibido."));
    }

    @Test
    void deveExcluirMesaComSessaoAtivaDerrubandoOsJogadores() throws Exception {
        String root = entrarComoRoot();
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectarAoChat(mesaId, mestre.token());
        ClienteChat chatDoJogador = conectarAoChat(mesaId, jogador.conta().token());

        getComo(root, MESAS + "?busca=" + nomeDaMesa(mesaId)).andExpect(jsonPath("$.itens[0].sessaoAtiva").value(true));
        postComo(root, MESAS + "/" + mesaId + "/exclusao", Map.of("motivo", "Golpe."))
                .andExpect(status().isNoContent());

        assertEquals("A equipe do Arcana excluiu esta mesa.",
                chatDoJogador.aguardar("SESSAO_ENCERRADA").get("content").asText());
        assertEquals(WebSocket.NORMAL_CLOSURE, chatDoMestre.aguardarFechamento());
        Integer mesas = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM mesas WHERE id = ?", Integer.class, mesaId);
        assertEquals(0, mesas);
        getComo(root, "/api/painel/auditoria").andExpect(jsonPath("$.itens[0].acao").value("EXCLUIR_MESA"));
    }

    @Test
    void deveRemoverACapaDiretoEEncerrarADenunciaPendente() throws Exception {
        String root = entrarComoRoot();
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        Conta denunciante = registrar("JOGADOR");
        mockMvc.perform(put("/api/tables/" + mesaId + "/capa").header("Authorization", "Bearer " + mestre.token())
                        .contentType("image/png").content(capaPng()))
                .andExpect(status().isNoContent());
        Long chamadoId = corpo(postComo(denunciante.token(), "/api/tables/" + mesaId + "/capa/denuncia", Map.of())
                .andExpect(status().isCreated())).get("id").asLong();

        postComo(root, MESAS + "/" + mesaId + "/remocao-da-capa", Map.of("motivo", "Imagem ofensiva."))
                .andExpect(status().isNoContent());

        getComo(mestre.token(), "/api/tables/" + mesaId + "/capa").andExpect(status().isNoContent());
        getComo(denunciante.token(), "/api/suporte/chamados/" + chamadoId)
                .andExpect(jsonPath("$.chamado.status").value("RESOLVIDO"))
                .andExpect(jsonPath("$.chamado.decisaoCapa").value("REMOVIDA"));
        postComo(root, MESAS + "/" + mesaId + "/remocao-da-capa", Map.of("motivo", "de novo"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveNegarModeracaoDeMesasAQuemNaoEhRoot() throws Exception {
        String root = entrarComoRoot();
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);

        getComo(mestre.token(), MESAS).andExpect(status().isNotFound());
        postComo(mestre.token(), MESAS + "/" + mesaId + "/exclusao", Map.of("motivo", "x"))
                .andExpect(status().isNotFound());
        postComo(mestre.token(), MESAS + "/" + mesaId + "/encerramento", Map.of("motivo", "x"))
                .andExpect(status().isNotFound());
        getComo(null, MESAS).andExpect(status().isUnauthorized());
        postComo(root, MESAS + "/" + mesaId + "/exclusao", Map.of("motivo", " ")).andExpect(status().isBadRequest());
        getComo(mestre.token(), "/api/tables/" + mesaId).andExpect(status().isOk());
    }
}
