package com.arcana.backend.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SuporteIT extends IntegracaoTest {

    private static final String CHAMADOS = "/api/suporte/chamados";
    private static final String PAINEL = "/api/painel/chamados";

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

    private Long abrirChamado(String token, String assunto) throws Exception {
        JsonNode criado = corpo(postComo(token, CHAMADOS, Map.of(
                "categoria", "BUG", "assunto", assunto, "mensagem", "Aconteceu algo estranho."))
                .andExpect(status().isCreated()));
        return criado.get("chamado").get("id").asLong();
    }

    @Test
    void deveConversarEntreAutorEEquipeSemExporOChamadoAOutrosUsuarios() throws Exception {
        Conta autor = registrar("JOGADOR");
        Conta curioso = registrar("JOGADOR");
        String root = entrarComoRoot();
        Long chamadoId = abrirChamado(autor.token(), "Dado não rola");

        getComo(autor.token(), CHAMADOS).andExpect(jsonPath("$[0].id").value(chamadoId));
        getComo(curioso.token(), CHAMADOS + "/" + chamadoId).andExpect(status().isNotFound());
        postComo(curioso.token(), CHAMADOS + "/" + chamadoId + "/mensagens", Map.of("texto", "olá"))
                .andExpect(status().isNotFound());

        postComo(root, CHAMADOS + "/" + chamadoId + "/mensagens", Map.of("texto", "Estamos verificando."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chamado.status").value("EM_ANDAMENTO"));

        getComo(autor.token(), CHAMADOS + "/" + chamadoId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagens.length()").value(2))
                .andExpect(jsonPath("$.mensagens[1].autorNome").value("Equipe Arcana"))
                .andExpect(jsonPath("$.mensagens[1].doSuporte").value(true));
    }

    @Test
    void deveLiberarAPainelDeChamadosApenasParaRoot() throws Exception {
        Conta autor = registrar("JOGADOR");
        String root = entrarComoRoot();
        Long chamadoId = abrirChamado(autor.token(), "Sugestão de tema");

        getComo(root, PAINEL + "?status=ABERTO").andExpect(status().isOk());
        getComo(root, PAINEL + "/contagem").andExpect(status().isOk()).andExpect(jsonPath("$.abertos").isNumber());
        patchComo(root, PAINEL + "/" + chamadoId + "/status", Map.of("status", "RESOLVIDO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chamado.status").value("RESOLVIDO"));

        getComo(autor.token(), PAINEL).andExpect(status().isNotFound());
        getComo(autor.token(), PAINEL + "/contagem").andExpect(status().isNotFound());
        patchComo(autor.token(), PAINEL + "/" + chamadoId + "/status", Map.of("status", "ABERTO"))
                .andExpect(status().isNotFound());
        getComo(null, PAINEL).andExpect(status().isUnauthorized());
    }

    @Test
    void deveRecusarChamadoSemAssuntoOuComTextoLongoDemais() throws Exception {
        Conta autor = registrar("JOGADOR");

        postComo(autor.token(), CHAMADOS, Map.of("categoria", "BUG", "assunto", " ", "mensagem", "x"))
                .andExpect(status().isBadRequest());
        postComo(autor.token(), CHAMADOS, Map.of("categoria", "BUG", "assunto", "ok", "mensagem", "x".repeat(2001)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveEsconderACapaDenunciadaAteORootDecidir() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        Conta denunciante = registrar("JOGADOR");
        Conta outro = registrar("JOGADOR");
        String root = entrarComoRoot();
        String capa = "/api/tables/" + mesaId + "/capa";
        mockMvc.perform(put(capa).header("Authorization", "Bearer " + mestre.token())
                        .contentType("image/png").content(capaPng()))
                .andExpect(status().isNoContent());

        postComo(mestre.token(), capa + "/denuncia", Map.of()).andExpect(status().isBadRequest());
        JsonNode denuncia = corpo(postComo(denunciante.token(), capa + "/denuncia", Map.of("motivo", "Ofensiva"))
                .andExpect(status().isCreated()));
        postComo(denunciante.token(), capa + "/denuncia", Map.of()).andExpect(status().isConflict());

        getComo(outro.token(), capa).andExpect(status().isNoContent());
        getComo(mestre.token(), capa).andExpect(status().isOk());
        getComo(root, capa).andExpect(status().isOk());
        getComo(mestre.token(), "/api/tables/" + mesaId).andExpect(jsonPath("$.capaOculta").value(true));

        Long chamadoId = denuncia.get("id").asLong();
        postComo(denunciante.token(), PAINEL + "/" + chamadoId + "/decisao-da-capa", Map.of("decisao", "MANTIDA"))
                .andExpect(status().isNotFound());
        postComo(root, PAINEL + "/" + chamadoId + "/decisao-da-capa", Map.of("decisao", "MANTIDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chamado.decisaoCapa").value("MANTIDA"))
                .andExpect(jsonPath("$.chamado.status").value("RESOLVIDO"));

        getComo(outro.token(), capa).andExpect(status().isOk());

        postComo(outro.token(), capa + "/denuncia", Map.of()).andExpect(status().isCreated());
        JsonNode pendentes = corpo(getComo(root, PAINEL + "?categoria=DENUNCIA_CAPA&status=ABERTO"));
        Long segundaDenuncia = pendentes.get(0).get("id").asLong();
        postComo(root, PAINEL + "/" + segundaDenuncia + "/decisao-da-capa", Map.of("decisao", "REMOVIDA"))
                .andExpect(status().isOk());

        Integer capas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM mesa_capas WHERE mesa_id = ?", Integer.class, mesaId);
        assertEquals(0, capas);
        getComo(root, "/api/painel/auditoria")
                .andExpect(jsonPath("$.itens[0].acao").value("REMOVER_CAPA"))
                .andExpect(jsonPath("$.itens[0].alvoId").value(mesaId))
                .andExpect(jsonPath("$.itens[0].rootUsername").value("raiz_teste_a"))
                .andExpect(jsonPath("$.itens[1].acao").value("MANTER_CAPA"));
    }
}
