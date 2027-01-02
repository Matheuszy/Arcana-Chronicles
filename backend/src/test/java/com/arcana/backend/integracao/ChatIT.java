package com.arcana.backend.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChatIT extends IntegracaoTest {

    private final List<ClienteChat> clientes = new ArrayList<>();

    @AfterEach
    void fecharClientes() {
        clientes.forEach(ClienteChat::fechar);
    }

    private ClienteChat conectar(Long mesaId, Conta conta) throws Exception {
        ClienteChat cliente = conectarAoChat(mesaId, conta.token());
        clientes.add(cliente);
        cliente.aguardar("HISTORICO");
        return cliente;
    }

    @FunctionalInterface
    private interface Condicao {
        boolean atendida() throws Exception;
    }

    private void aguardarAte(Condicao condicao) throws Exception {
        long limite = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (!condicao.atendida()) {
            if (System.nanoTime() > limite) {
                throw new AssertionError("A condição não foi atendida a tempo.");
            }
            Thread.sleep(50);
        }
    }

    private static final Map<String, Object> ROLAGEM_D20 = Map.of(
            "type", "ROLAGEM",
            "canal", "ROLAGENS",
            "rollRequest", Map.of("lados", 20, "quantidade", 1, "modificador", 3, "modo", "NORMAL"));

    @Test
    void deveRecusarATrocaDePapelEnquantoAContaEstaConectadaAUmaSala() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat cliente = conectar(mesaId, jogador.conta());

        putComo(jogador.conta().token(), "/api/users/papel-ativo", Map.of("papel", "MESTRE"))
                .andExpect(status().isConflict());
        putComo(mestre.token(), "/api/users/papel-ativo", Map.of("papel", "JOGADOR"))
                .andExpect(status().isOk());

        cliente.fechar();
        clientes.remove(cliente);
        aguardarAte(() -> putComo(jogador.conta().token(), "/api/users/papel-ativo", Map.of("papel", "MESTRE"))
                .andReturn().getResponse().getStatus() == 200);
    }

    @Test
    void deveSincronizarONomeNaSalaQuandoAContaERenomeadaDuranteASessao() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());
        String nomeAntigo = jogador.conta().username();
        String novoNome = nomeAntigo + "r";

        putComo(jogador.conta().token(), "/api/users/" + jogador.conta().id(),
                Map.of("username", novoNome, "email", novoNome + "@arcana.test"))
                .andExpect(status().isOk());

        chatDoMestre.aguardarConteudo(nomeAntigo + " agora se chama " + novoNome + ".");
        chatDoJogador.enviar(Map.of(
                "type", "ROLAGEM",
                "canal", "ROLAGENS",
                "diceResult", Map.of("expression", "1d20", "rolls", List.of(20), "modifier", 0, "total", 20),
                "rollRequest", Map.of("lados", 20, "quantidade", 1, "modificador", 0, "modo", "NORMAL")));
        assertEquals(novoNome, chatDoMestre.aguardar("ROLAGEM").get("authorName").asText());

        String participantes = corpo(getComo(jogador.conta().token(), "/api/tables/" + mesaId))
                .get("participants").toString();
        assertTrue(participantes.contains(novoNome));
        assertTrue(!participantes.contains("\"" + nomeAntigo + "\""));
    }

    @Test
    void deveAvisarASalaQuandoUmParticipanteTrocaAFotoDePerfilDuranteASessao() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        conectar(mesaId, jogador.conta());
        byte[] imagem = new byte[1024];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        System.arraycopy(assinatura, 0, imagem, 0, assinatura.length);

        mockMvc.perform(put("/api/users/" + jogador.conta().id() + "/foto")
                        .header("Authorization", "Bearer " + jogador.conta().token())
                        .contentType("image/png")
                        .content(imagem))
                .andExpect(status().isNoContent());

        chatDoMestre.aguardar("PARTICIPANTES");
        JsonNode participantes = corpo(getComo(mestre.token(), "/api/tables/" + mesaId)).get("participants");
        for (JsonNode participante : participantes) {
            boolean ehOJogador = participante.get("userId").asLong() == jogador.conta().id();
            assertEquals(ehOJogador, !participante.get("fotoAtualizadaEm").isNull());
        }
    }

    @Test
    void deveExigirOPapelCertoParaEntrarNaSalaDaMesa() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);

        trocarPapel(jogador.conta(), "MESTRE");
        assertEquals(403, statusDoHandshake(mesaId, jogador.conta().token()));
        trocarPapel(jogador.conta(), "JOGADOR");
        assertEquals(101, statusDoHandshake(mesaId, jogador.conta().token()));

        trocarPapel(mestre, "JOGADOR");
        assertEquals(403, statusDoHandshake(mesaId, mestre.token()));
    }

    @Test
    void deveRecusarConexaoSemTokenOuComTokenInvalido() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);

        assertEquals(401, statusDoHandshake(mesaId, null));
        assertEquals(401, statusDoHandshake(mesaId, "token.invalido.qualquer"));
    }

    @Test
    void deveRecusarConexaoDeQuemNaoParticipaDaMesa() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        Conta estranho = registrar("JOGADOR");

        assertEquals(403, statusDoHandshake(mesaId, estranho.token()));
        assertEquals(404, statusDoHandshake(999_999L, mestre.token()));
    }

    @Test
    void deveRecusarConexaoDeOrigemNaoPermitida() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);

        assertEquals(403, statusDoHandshake(mesaId, mestre.token(), "http://site-malicioso.example"));
        assertEquals(101, statusDoHandshake(mesaId, mestre.token()));
    }

    @Test
    void deveEntregarHistoricoEPresencaParaQuemConecta() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);

        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        chatDoMestre.enviar(Map.of("type", "TEXTO", "canal", "CONVERSA", "content", "Bem-vindos à taverna."));
        chatDoMestre.aguardarConteudo("Bem-vindos à taverna.");

        ClienteChat chatDoJogador = conectarAoChat(mesaId, jogador.conta().token());
        clientes.add(chatDoJogador);
        JsonNode sincronizacao = chatDoJogador.aguardar("HISTORICO");

        List<String> conversa = new ArrayList<>();
        sincronizacao.get("historico").get("CONVERSA").forEach(m -> conversa.add(m.get("content").asText()));
        assertTrue(conversa.contains("Bem-vindos à taverna."));
        assertEquals(2, sincronizacao.get("presentes").size());
        assertEquals("MESTRE", sincronizacao.get("presentes").get(0).get("role").asText());

        assertEquals(2, chatDoMestre.aguardar("PRESENCA").get("presentes").size());
    }

    @Test
    void deveCalcularRolagemNoServidorEUsarAutorDaSessao() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());

        chatDoJogador.enviar(Map.of(
                "type", "ROLAGEM",
                "canal", "ROLAGENS",
                "authorName", "Mestre Falso",
                "diceResult", Map.of("expression", "1d20", "rolls", List.of(20), "modifier", 0, "total", 999),
                "rollRequest", Map.of("lados", 20, "quantidade", 1, "modificador", 3, "modo", "NORMAL")));

        JsonNode rolagem = chatDoMestre.aguardar("ROLAGEM");
        int dado = rolagem.get("diceResult").get("rolls").get(0).asInt();
        assertTrue(dado >= 1 && dado <= 20);
        assertEquals(dado + 3, rolagem.get("diceResult").get("total").asInt());
        assertEquals(jogador.conta().username(), rolagem.get("authorName").asText());
        assertEquals(String.valueOf(jogador.conta().id()), rolagem.get("authorId").asText());
        assertEquals("ROLAGENS", rolagem.get("canal").asText());
    }

    @Test
    void deveBloquearMensagensEnquantoAMesaEstaPausada() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());

        patchComo(mestre.token(), "/api/tables/" + mesaId + "/status", Map.of("status", "PAUSADA"))
                .andExpect(status().isOk());
        assertEquals("PAUSADA", chatDoJogador.aguardar("STATUS_MESA").get("content").asText());

        chatDoJogador.enviar(ROLAGEM_D20);
        assertTrue(chatDoJogador.aguardar("SISTEMA").get("content").asText().startsWith("A mesa está pausada."));

        patchComo(mestre.token(), "/api/tables/" + mesaId + "/status", Map.of("status", "EM_ANDAMENTO"))
                .andExpect(status().isOk());
        chatDoJogador.aguardar("STATUS_MESA");
        chatDoJogador.enviar(ROLAGEM_D20);
        assertEquals(jogador.conta().username(), chatDoMestre.aguardar("ROLAGEM").get("authorName").asText());
    }

    @Test
    void deveEncerrarSessaoEApagarHistoricoQuandoOMestreEncerraAMesa() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());

        deleteComo(mestre.token(), "/api/tables/" + mesaId).andExpect(status().isConflict());

        patchComo(mestre.token(), "/api/tables/" + mesaId + "/status", Map.of("status", "ENCERRADA"))
                .andExpect(status().isOk());

        assertEquals("O mestre encerrou a mesa.", chatDoJogador.aguardar("SESSAO_ENCERRADA").get("content").asText());
        assertEquals(WebSocket.NORMAL_CLOSURE, chatDoJogador.aguardarFechamento());
        assertEquals(403, statusDoHandshake(mesaId, jogador.conta().token()));

        deleteComo(mestre.token(), "/api/tables/" + mesaId).andExpect(status().isNoContent());
    }

    @Test
    void deveDesconectarJogadorRemovidoEImpedirQueVolte() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());

        deleteComo(mestre.token(), "/api/tables/" + mesaId + "/participantes/" + jogador.conta().id())
                .andExpect(status().isOk());

        assertEquals("O mestre removeu você da mesa.", chatDoJogador.aguardar("REMOVIDO_DA_MESA").get("content").asText());
        assertEquals(WebSocket.NORMAL_CLOSURE, chatDoJogador.aguardarFechamento());
        chatDoMestre.aguardar("PARTICIPANTES");
        assertEquals(403, statusDoHandshake(mesaId, jogador.conta().token()));
    }

    @Test
    void deveAvisarAMesaQuandoUmNovoJogadorEAceito() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);

        jogadorAceitoNaMesa(mestre, mesaId);

        chatDoMestre.aguardar("PARTICIPANTES");
    }

    private JsonNode aguardarCombates(ClienteChat cliente, Predicate<JsonNode> condicao) throws Exception {
        long limite = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < limite) {
            JsonNode combates = cliente.aguardar("COMBATE").get("combates");
            if (condicao.test(combates)) {
                return combates;
            }
        }
        throw new AssertionError("O estado esperado do combate não chegou a tempo.");
    }

    private void iniciarCombate(ClienteChat chatDoMestre, List<Long> jogadores) throws Exception {
        chatDoMestre.enviar(Map.of("type", "COMBATE_INICIAR",
                "comandoCombate", Map.of("nome", "Emboscada na ponte", "jogadores", jogadores)));
        aguardarCombates(chatDoMestre, combates -> combates.get("completos").size() == 1);
    }

    private int combatesSalvos(Long mesaId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM mesa_combates WHERE mesa_id = ?", Integer.class, mesaId);
    }

    private void encerrarSessao(ClienteChat chatDoMestre, ClienteChat... outros) throws Exception {
        chatDoMestre.enviar(Map.of("type", "SESSAO_ENCERRAR"));
        assertEquals(WebSocket.NORMAL_CLOSURE, chatDoMestre.aguardarFechamento());
        for (ClienteChat outro : outros) {
            assertEquals(WebSocket.NORMAL_CLOSURE, outro.aguardarFechamento());
        }
    }

    @Test
    void deveRetomarOCombateQuandoASessaoEReabertaDepoisDoMestreSair() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));

        chatDoJogador.enviar(Map.of("type", "COMBATE_ROLAR", "comandoCombate", Map.of("modo", "NORMAL")));
        JsonNode emAndamento = aguardarCombates(chatDoMestre,
                combates -> "EM_ANDAMENTO".equals(combates.path("completos").path(0).path("fase").asText()))
                .get("completos").get(0);
        encerrarSessao(chatDoMestre, chatDoJogador);
        assertEquals(1, combatesSalvos(mesaId));

        JsonNode retomadoPeloMestre = conectar(mesaId, mestre).aguardar("COMBATE").get("combates").get("completos");
        JsonNode retomadoPeloJogador = conectar(mesaId, jogador.conta()).aguardar("COMBATE").get("combates")
                .get("completos");

        assertEquals(emAndamento, retomadoPeloMestre.get(0));
        assertEquals("Emboscada na ponte", retomadoPeloJogador.get(0).get("nome").asText());
        assertEquals(emAndamento.get("participantes").get(0).get("iniciativa"),
                retomadoPeloJogador.get(0).get("participantes").get(0).get("iniciativa"));
    }

    @Test
    void deveTirarDoCombateSalvoQuemDeixaAMesaEnquantoASalaEstaVazia() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa aria = jogadorAceitoNaMesa(mestre, mesaId);
        JogadorNaMesa brom = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDaAria = conectar(mesaId, aria.conta());
        ClienteChat chatDoBrom = conectar(mesaId, brom.conta());
        iniciarCombate(chatDoMestre, List.of(aria.conta().id(), brom.conta().id()));
        encerrarSessao(chatDoMestre, chatDaAria, chatDoBrom);

        deleteComo(mestre.token(), "/api/tables/" + mesaId + "/participantes/" + brom.conta().id())
                .andExpect(status().isOk());

        JsonNode participantes = conectar(mesaId, mestre).aguardar("COMBATE").get("combates").get("completos")
                .get(0).get("participantes");
        assertEquals(1, participantes.size());
        assertEquals(String.valueOf(aria.conta().id()), participantes.get(0).get("id").asText());
    }

    @Test
    void deveApagarOsCombatesSalvosQuandoAMesaEEncerrada() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        conectar(mesaId, jogador.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));
        assertEquals(1, combatesSalvos(mesaId));

        patchComo(mestre.token(), "/api/tables/" + mesaId + "/status", Map.of("status", "ENCERRADA"))
                .andExpect(status().isOk());

        assertEquals(0, combatesSalvos(mesaId));
    }

    @Test
    void deveApagarOCombateSalvoQuandoOMestreEncerraOCombate() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        conectar(mesaId, jogador.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));

        chatDoMestre.enviar(Map.of("type", "COMBATE_ENCERRAR", "comandoCombate", Map.of()));
        aguardarCombates(chatDoMestre, combates -> combates.get("completos").isEmpty());

        assertEquals(0, combatesSalvos(mesaId));
    }

    @Test
    void deveGuardarAArenaEAsPosicoesDosTokensEntreSessoes() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));
        String entradaDoJogador = String.valueOf(jogador.conta().id());

        chatDoMestre.enviar(Map.of("type", "ARENA_CONFIGURAR",
                "comandoCombate", Map.of("largura", 24, "altura", 18, "metrosPorQuadrado", 3)));
        chatDoMestre.enviar(Map.of("type", "ARENA_MOVER",
                "comandoCombate", Map.of("entradaId", entradaDoJogador, "x", 11, "y", 9)));
        chatDoMestre.enviar(Map.of("type", "ARENA_TAMANHO",
                "comandoCombate", Map.of("entradaId", entradaDoJogador, "tamanho", "GRANDE")));
        aguardarCombates(chatDoJogador, combates ->
                "GRANDE".equals(combates.path("completos").path(0).path("participantes").path(0).path("tamanho").asText()));
        encerrarSessao(chatDoMestre, chatDoJogador);

        JsonNode retomado = conectar(mesaId, jogador.conta()).aguardar("COMBATE").get("combates").get("completos").get(0);

        assertEquals(24, retomado.get("arena").get("largura").asInt());
        assertEquals(18, retomado.get("arena").get("altura").asInt());
        assertEquals(3.0, retomado.get("arena").get("metrosPorQuadrado").asDouble());
        JsonNode token = retomado.get("participantes").get(0);
        assertEquals(11, token.get("x").asInt());
        assertEquals(9, token.get("y").asInt());
        assertEquals("GRANDE", token.get("tamanho").asText());
    }

    @Test
    void deveMandarOMarcadorDaArenaSoAoMestreEAosJogadoresDoCombate() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        JogadorNaMesa deFora = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());
        ClienteChat chatDeFora = conectar(mesaId, deFora.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));
        String combateId = aguardarCombates(chatDoJogador, combates -> combates.get("completos").size() == 1)
                .get("completos").get(0).get("id").asText();

        chatDoJogador.enviar(Map.of("type", "ARENA_MARCAR",
                "comandoCombate", Map.of("combateId", combateId, "x", 4, "y", 7)));

        JsonNode marcador = chatDoMestre.aguardar("ARENA_MARCADOR").get("marcador");
        assertEquals(combateId, marcador.get("combateId").asText());
        assertEquals(4, marcador.get("x").asInt());
        assertEquals(7, marcador.get("y").asInt());
        assertTrue(marcador.get("autor").asText().startsWith("heroi"));
        assertEquals(4, chatDoJogador.aguardar("ARENA_MARCADOR").get("marcador").get("x").asInt());

        chatDoMestre.enviar(Map.of("type", "TEXTO", "content", "fim do marcador"));
        assertTrue(chatDeFora.tiposRecebidosAte("TEXTO").stream().noneMatch("ARENA_MARCADOR"::equals));
    }

    private static byte[] imagemWebp() {
        byte[] conteudo = new byte[1024];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 0, 4);
        System.arraycopy("WEBP".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 8, 4);
        conteudo[1023] = 7;
        return conteudo;
    }

    @Test
    void deveMostrarAFotoDaFichaNoTokenSoParaOMestreEOsJogadoresDoCombate() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        JogadorNaMesa deFora = jogadorAceitoNaMesa(mestre, mesaId);
        Conta estranho = registrar("JOGADOR");
        byte[] foto = imagemWebp();
        mockMvc.perform(put("/api/characters/" + jogador.personagemId() + "/foto")
                        .header("Authorization", "Bearer " + jogador.conta().token())
                        .contentType("image/webp")
                        .content(foto))
                .andExpect(status().isNoContent());
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));

        JsonNode combate = aguardarCombates(chatDoJogador, combates -> combates.get("completos").size() == 1)
                .get("completos").get(0);
        JsonNode token = combate.get("participantes").get(0);
        assertEquals(jogador.personagemId(), token.get("personagemId").asLong());
        assertFalse(token.get("fotoAtualizadaEm").isNull());
        String url = "/api/tables/" + mesaId + "/combates/" + combate.get("id").asText() + "/tokens/";

        for (Conta quemVe : List.of(mestre, jogador.conta())) {
            getComo(quemVe.token(), url + token.get("id").asText() + "/foto")
                    .andExpect(status().isOk())
                    .andExpect(content().bytes(foto));
        }
        getComo(deFora.conta().token(), url + token.get("id").asText() + "/foto").andExpect(status().isForbidden());
        getComo(estranho.token(), url + token.get("id").asText() + "/foto").andExpect(status().isForbidden());
        getComo(mestre.token(), url + "monstro-99/foto").andExpect(status().isNotFound());
        getComo(jogador.conta().token(), "/api/tables/" + mesaId + "/combates/outro/tokens/x/foto")
                .andExpect(status().isForbidden());
    }

    private static byte[] mapaWebp(int largura, int altura) {
        byte[] conteudo = new byte[2048];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 0, 4);
        System.arraycopy("WEBP".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 8, 4);
        System.arraycopy("VP8X".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 12, 4);
        for (int i = 0; i < 3; i++) {
            conteudo[24 + i] = (byte) ((largura - 1) >> (8 * i));
            conteudo[27 + i] = (byte) ((altura - 1) >> (8 * i));
        }
        conteudo[2047] = 9;
        return conteudo;
    }

    private ResultActions enviarFundo(String token, String url, byte[] imagem)
            throws Exception {
        return mockMvc.perform(put(url)
                .header("Authorization", "Bearer " + token)
                .contentType("image/webp")
                .content(imagem));
    }

    @Test
    void deveGuardarCalibrarEApagarOFundoDaArenaSoPeloMestre() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        JogadorNaMesa deFora = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));
        String combateId = aguardarCombates(chatDoJogador, combates -> combates.get("completos").size() == 1)
                .get("completos").get(0).get("id").asText();
        String url = "/api/tables/" + mesaId + "/combates/" + combateId + "/arena/fundo";
        byte[] mapa = mapaWebp(2000, 1500);

        enviarFundo(jogador.conta().token(), url, mapa).andExpect(status().isForbidden());
        enviarFundo(mestre.token(), url, mapa).andExpect(status().isNoContent());

        JsonNode arena = aguardarCombates(chatDoJogador,
                combates -> !combates.path("completos").path(0).path("arena").path("fundo").isNull())
                .get("completos").get(0).get("arena");
        assertEquals(2000, arena.get("fundo").get("larguraPx").asInt());
        assertEquals(100, arena.get("fundo").get("quadradoPx").asInt());
        assertEquals(20, arena.get("largura").asInt());
        for (Conta quemVe : List.of(mestre, jogador.conta())) {
            getComo(quemVe.token(), url).andExpect(status().isOk()).andExpect(content().bytes(mapa));
        }
        getComo(deFora.conta().token(), url).andExpect(status().isForbidden());

        chatDoMestre.enviar(Map.of("type", "ARENA_CONFIGURAR", "comandoCombate", Map.of(
                "combateId", combateId, "quadradoPx", 50, "deslocamentoXPx", 10, "linhasVisiveis", false)));
        JsonNode calibrada = aguardarCombates(chatDoJogador,
                combates -> combates.path("completos").path(0).path("arena").path("fundo").path("quadradoPx").asInt() == 50)
                .get("completos").get(0).get("arena");
        assertEquals(39, calibrada.get("largura").asInt());
        assertEquals(30, calibrada.get("altura").asInt());
        assertFalse(calibrada.get("fundo").get("linhasVisiveis").asBoolean());

        mockMvc.perform(delete(url).header("Authorization", "Bearer " + jogador.conta().token()))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(url).header("Authorization", "Bearer " + mestre.token()))
                .andExpect(status().isNoContent());
        aguardarCombates(chatDoJogador,
                combates -> combates.path("completos").path(0).path("arena").path("fundo").isNull());
        getComo(jogador.conta().token(), url).andExpect(status().isNoContent());
        assertEquals(0, fundosSalvos(combateId));
    }

    @Test
    void deveApagarOFundoJuntoComOCombateEncerrado() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));
        String combateId = jdbcTemplate.queryForObject("SELECT id FROM mesa_combates WHERE mesa_id = ?", String.class,
                mesaId);
        enviarFundo(mestre.token(), "/api/tables/" + mesaId + "/combates/" + combateId + "/arena/fundo",
                mapaWebp(800, 600)).andExpect(status().isNoContent());
        assertEquals(1, fundosSalvos(combateId));

        chatDoMestre.enviar(Map.of("type", "COMBATE_ENCERRAR", "comandoCombate", Map.of("combateId", combateId)));
        aguardarCombates(chatDoMestre, combates -> combates.get("completos").isEmpty());

        assertEquals(0, fundosSalvos(combateId));
    }

    private int fundosSalvos(String combateId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM arena_fundos WHERE combate_id = ?", Integer.class,
                combateId);
    }

    @Test
    void deveLevarAVidaDaFichaParaOTokenEGuardarNoCombateSalvo() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));
        JsonNode inicial = aguardarCombates(chatDoJogador, combates -> combates.get("completos").size() == 1)
                .get("completos").get(0).get("participantes").get(0).get("vida");
        int maximaInicial = inicial.get("maxima").asInt();

        postComo(jogador.conta().token(), "/api/characters/" + jogador.personagemId() + "/rolagens/vida",
                Map.of("lados", 6, "quantidade", 1)).andExpect(status().isOk());

        JsonNode vida = aguardarCombates(chatDoMestre, combates -> combates.path("completos").path(0)
                .path("participantes").path(0).path("vida").path("maxima").asInt() > maximaInicial)
                .get("completos").get(0).get("participantes").get(0).get("vida");
        Integer maximaSalva = jdbcTemplate.queryForObject("""
                SELECT e.vida_maxima FROM mesa_combate_entradas e
                JOIN mesa_combates c ON c.id = e.combate_id
                WHERE c.mesa_id = ?
                """, Integer.class, mesaId);
        assertEquals(vida.get("maxima").asInt(), maximaSalva);
    }

    @Test
    void devePrepararOMapaEscondidoDosJogadoresAteOMestreMostrarComAsAreasPintadas() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDoJogador = conectar(mesaId, jogador.conta());
        iniciarCombate(chatDoMestre, List.of(jogador.conta().id()));
        String combateId = jdbcTemplate.queryForObject("SELECT id FROM mesa_combates WHERE mesa_id = ?", String.class,
                mesaId);
        String url = "/api/tables/" + mesaId + "/combates/" + combateId + "/arena/fundo";
        byte[] mapa = mapaWebp(800, 600);

        enviarFundo(mestre.token(), url + "?preparar=true", mapa).andExpect(status().isNoContent());

        JsonNode emPreparo = aguardarCombates(chatDoJogador, combates -> combates.path("completos").path(0)
                .path("arena").path("mapaEmPreparo").asBoolean()).get("completos").get(0).get("arena");
        assertTrue(emPreparo.get("fundo").isNull());
        getComo(jogador.conta().token(), url).andExpect(status().isNoContent());
        getComo(mestre.token(), url).andExpect(status().isOk()).andExpect(content().bytes(mapa));

        chatDoMestre.enviar(Map.of("type", "ARENA_EFEITOS", "comandoCombate",
                Map.of("combateId", combateId, "sombra", "AQ==", "chuva", "Ag==")));
        aguardarCombates(chatDoMestre, combates -> "AQ==".equals(combates.path("completos").path(0).path("arena")
                .path("sombra").asText()));
        assertNotNull(jdbcTemplate.queryForObject("SELECT sombra_celulas FROM mesa_combates WHERE id = ?",
                byte[].class, combateId));

        chatDoMestre.enviar(Map.of("type", "ARENA_MOSTRAR_MAPA", "comandoCombate", Map.of("combateId", combateId)));

        JsonNode mostrado = aguardarCombates(chatDoJogador, combates -> !combates.path("completos").path(0)
                .path("arena").path("mapaEmPreparo").asBoolean(true)).get("completos").get(0).get("arena");
        assertEquals(800, mostrado.get("fundo").get("larguraPx").asInt());
        assertEquals("AQ==", mostrado.get("sombra").asText());
        assertEquals("Ag==", mostrado.get("chuva").asText());
        assertNotNull(jdbcTemplate.queryForObject("SELECT chuva_celulas FROM mesa_combates WHERE id = ?",
                byte[].class, combateId));
        getComo(jogador.conta().token(), url).andExpect(status().isOk()).andExpect(content().bytes(mapa));
        assertFalse(jdbcTemplate.queryForObject("SELECT fundo_em_preparo FROM mesa_combates WHERE id = ?",
                Boolean.class, combateId));
    }

    @Test
    void deveManterOCanalSecretoLongeDoMestre() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa aria = jogadorAceitoNaMesa(mestre, mesaId);
        JogadorNaMesa brom = jogadorAceitoNaMesa(mestre, mesaId);
        ClienteChat chatDoMestre = conectar(mesaId, mestre);
        ClienteChat chatDaAria = conectar(mesaId, aria.conta());
        ClienteChat chatDoBrom = conectar(mesaId, brom.conta());

        chatDaAria.enviar(Map.of("type", "TEXTO_SECRETO", "canal", "SEGREDO", "content", "o mestre vai trair a gente"));
        JsonNode segredo = chatDoBrom.aguardar("TEXTO_SECRETO");
        assertEquals("o mestre vai trair a gente", segredo.get("content").asText());
        assertEquals("SEGREDO", segredo.get("canal").asText());

        chatDaAria.enviar(Map.of("type", "TEXTO", "canal", "CONVERSA", "content", "tudo certo por aqui"));
        assertFalse(chatDoMestre.tiposRecebidosAte("TEXTO").contains("TEXTO_SECRETO"));

        chatDoMestre.enviar(Map.of("type", "TEXTO_SECRETO", "canal", "SEGREDO", "content", "estou ouvindo"));
        chatDoMestre.aguardarConteudo("O canal secreto é só dos jogadores.");

        ClienteChat mestreReconectado = conectarAoChat(mesaId, mestre.token());
        clientes.add(mestreReconectado);
        assertFalse(mestreReconectado.aguardar("HISTORICO").get("historico").has("SEGREDO"));
        ClienteChat bromReconectado = conectarAoChat(mesaId, brom.conta().token());
        clientes.add(bromReconectado);
        assertEquals(1, bromReconectado.aguardar("HISTORICO").get("historico").get("SEGREDO").size());
    }
}
