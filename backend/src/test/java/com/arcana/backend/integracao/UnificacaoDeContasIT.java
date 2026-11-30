package com.arcana.backend.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UnificacaoDeContasIT extends IntegracaoTest {

    private static final String UNIFICACAO = "/api/users/unificacao";

    private String emailDe(Conta conta) {
        return jdbcTemplate.queryForObject("SELECT email FROM usuarios WHERE id = ?", String.class, conta.id());
    }

    private void mesmoEmail(Conta contaQueRecebe, Conta contaDeReferencia) {
        jdbcTemplate.update("UPDATE usuarios SET email = ?, papel = 'MESTRE' WHERE id = ?",
                emailDe(contaDeReferencia), contaQueRecebe.id());
    }

    private void amizade(Conta remetente, Conta destinatario, String status) {
        jdbcTemplate.update("""
                INSERT INTO solicitacoes_amizade (remetente_id, destinatario_id, status, created_at)
                VALUES (?, ?, ?, NOW())
                """, remetente.id(), destinatario.id(), status);
    }

    private void bloqueio(Conta bloqueador, Conta bloqueado) {
        jdbcTemplate.update("INSERT INTO bloqueios_usuario (bloqueador_id, bloqueado_id, created_at) VALUES (?, ?, NOW())",
                bloqueador.id(), bloqueado.id());
    }

    private long contar(String sql, Object... parametros) {
        return jdbcTemplate.queryForObject(sql, Long.class, parametros);
    }

    private long amizadesAtivasEntre(Long umId, Long outroId) {
        return contar("""
                SELECT COUNT(*) FROM solicitacoes_amizade
                WHERE status IN ('PENDENTE', 'ACEITA')
                  AND LEAST(remetente_id, destinatario_id) = LEAST(?, ?)
                  AND GREATEST(remetente_id, destinatario_id) = GREATEST(?, ?)
                """, umId, outroId, umId, outroId);
    }

    private Map<String, String> pedido(String senhaDaOutraConta, String username) {
        return Map.of("senhaDaOutraConta", senhaDaOutraConta, "username", username, "novaSenha", "senha-unificada");
    }

    @Test
    void deveUnificarAsContasTransferindoTudoParaAContaDeJogador() throws Exception {
        Conta jogador = registrar("JOGADOR");
        Conta mestre = registrar("MESTRE");
        mesmoEmail(mestre, jogador);
        String codigoDoJogador = jdbcTemplate.queryForObject(
                "SELECT codigo_amigo FROM usuarios WHERE id = ?", String.class, jogador.id());

        Long mesaId = criarMesa(mestre);
        Long fichaDoJogador = criarPersonagem(jogador, "PLAYER");
        Long solicitacao = solicitarEntrada(jogador, mesaId, fichaDoJogador);
        postComo(mestre.token(), "/api/tables/" + mesaId + "/solicitacoes/" + solicitacao + "/aceitar", null)
                .andExpect(status().isOk());
        JogadorNaMesa outroJogador = jogadorAceitoNaMesa(mestre, mesaId);
        Long npcDoMestre = criarPersonagem(mestre, "BOSS");

        Conta amigoDosDois = registrar("JOGADOR");
        Conta amigoDoMestre = registrar("JOGADOR");
        Conta bloqueadoPeloMestre = registrar("JOGADOR");
        amizade(jogador, mestre, "ACEITA");
        amizade(jogador, amigoDosDois, "PENDENTE");
        amizade(amigoDosDois, mestre, "ACEITA");
        amizade(mestre, amigoDoMestre, "ACEITA");
        amizade(jogador, bloqueadoPeloMestre, "ACEITA");
        bloqueio(mestre, bloqueadoPeloMestre);
        jdbcTemplate.update("""
                INSERT INTO convites_mesa (mesa_id, remetente_id, convidado_id, status, created_at)
                VALUES (?, ?, ?, 'PENDENTE', NOW())
                """, mesaId, outroJogador.conta().id(), jogador.id());

        JsonNode login = corpo(postComo(null, "/api/users/login",
                Map.of("username", jogador.username(), "password", "senha-secreta")).andExpect(status().isOk()));
        assertEquals(true, login.get("unificacaoPendente").asBoolean());
        getComo(jogador.token(), UNIFICACAO)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contaAtual.username").value(jogador.username()))
                .andExpect(jsonPath("$.outraConta.username").value(mestre.username()))
                .andExpect(jsonPath("$.outraConta.papel").value("MESTRE"));

        postComo(jogador.token(), UNIFICACAO, pedido("senha-errada", jogador.username()))
                .andExpect(status().isBadRequest());
        postComo(jogador.token(), UNIFICACAO, pedido("senha-secreta", amigoDosDois.username()))
                .andExpect(status().isConflict());

        JsonNode unificada = corpo(postComo(jogador.token(), UNIFICACAO, pedido("senha-secreta", mestre.username()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(jogador.id()))
                .andExpect(jsonPath("$.username").value(mestre.username()))
                .andExpect(jsonPath("$.papel").value("JOGADOR"))
                .andExpect(jsonPath("$.unificacaoPendente").value(false)));

        assertEquals(0L, contar("SELECT COUNT(*) FROM usuarios WHERE id = ?", mestre.id()));
        assertEquals(codigoDoJogador, jdbcTemplate.queryForObject(
                "SELECT codigo_amigo FROM usuarios WHERE id = ?", String.class, jogador.id()));
        postComo(null, "/api/users/login", Map.of("username", mestre.username(), "password", "senha-unificada"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(jogador.id()))
                .andExpect(jsonPath("$.unificacaoPendente").value(false));
        getComo(unificada.get("token").asText(), UNIFICACAO).andExpect(status().isNoContent());

        assertEquals(jogador.id(), contar("SELECT master_id FROM mesas WHERE id = ?", mesaId));
        assertEquals(mestre.username(), jdbcTemplate.queryForObject(
                "SELECT master_name FROM mesas WHERE id = ?", String.class, mesaId));
        assertEquals(1L, contar("SELECT COUNT(*) FROM mesa_participantes WHERE mesa_id = ? AND user_id = ?",
                mesaId, jogador.id()));
        assertEquals("MESTRE", jdbcTemplate.queryForObject(
                "SELECT role FROM mesa_participantes WHERE mesa_id = ? AND user_id = ?", String.class, mesaId, jogador.id()));
        assertEquals(1L, contar("SELECT COUNT(*) FROM mesa_participantes WHERE mesa_id = ? AND user_id = ?",
                mesaId, outroJogador.conta().id()));
        assertEquals(0L, contar("SELECT COUNT(*) FROM solicitacoes_entrada WHERE mesa_id = ? AND user_id = ?",
                mesaId, jogador.id()));
        assertEquals(jogador.id(), contar("SELECT owner_id FROM personagens WHERE id = ?", npcDoMestre));
        assertEquals(jogador.id(), contar("SELECT owner_id FROM personagens WHERE id = ?", fichaDoJogador));

        assertEquals(1L, amizadesAtivasEntre(jogador.id(), amigoDosDois.id()));
        assertEquals("ACEITA", jdbcTemplate.queryForObject("""
                SELECT status FROM solicitacoes_amizade
                WHERE status IN ('PENDENTE', 'ACEITA') AND ? IN (remetente_id, destinatario_id)
                  AND ? IN (remetente_id, destinatario_id)
                """, String.class, jogador.id(), amigoDosDois.id()));
        assertEquals(1L, amizadesAtivasEntre(jogador.id(), amigoDoMestre.id()));
        assertEquals(0L, amizadesAtivasEntre(jogador.id(), bloqueadoPeloMestre.id()));
        assertEquals(1L, contar("SELECT COUNT(*) FROM bloqueios_usuario WHERE bloqueador_id = ? AND bloqueado_id = ?",
                jogador.id(), bloqueadoPeloMestre.id()));
        assertEquals(0L, contar("SELECT COUNT(*) FROM convites_mesa WHERE convidado_id = ?", jogador.id()));

        postComo(null, "/api/users/register", Map.of("username", nomeUnico("novo"), "email", emailDe(jogador),
                "password", "senha-secreta"))
                .andExpect(status().isConflict());
    }

    @Test
    void deveManterOPapelDaContaUsadaParaUnificarESemPendenciaParaContaSemPar() throws Exception {
        Conta jogador = registrar("JOGADOR");
        Conta mestre = registrar("MESTRE");
        Conta semPar = registrar("JOGADOR");
        mesmoEmail(mestre, jogador);

        getComo(semPar.token(), UNIFICACAO).andExpect(status().isNoContent());
        postComo(semPar.token(), UNIFICACAO, pedido("senha-secreta", semPar.username())).andExpect(status().isNotFound());

        postComo(mestre.token(), UNIFICACAO, pedido("senha-secreta", "  " + nomeUnico("unica") + " "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(jogador.id()))
                .andExpect(jsonPath("$.papel").value("MESTRE"));
        assertEquals("MESTRE", jdbcTemplate.queryForObject(
                "SELECT papel_ativo FROM usuarios WHERE id = ?", String.class, jogador.id()));
        getComo(mestre.token(), UNIFICACAO).andExpect(status().is4xxClientError());
    }
}
