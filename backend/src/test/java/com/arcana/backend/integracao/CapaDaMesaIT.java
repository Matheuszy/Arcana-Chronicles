package com.arcana.backend.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CapaDaMesaIT extends IntegracaoTest {

    private static byte[] png(int largura, int altura, int tamanho) {
        byte[] conteudo = new byte[tamanho];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        System.arraycopy(assinatura, 0, conteudo, 0, assinatura.length);
        conteudo[11] = 13;
        System.arraycopy("IHDR".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 12, 4);
        escreverInteiro(conteudo, 16, largura);
        escreverInteiro(conteudo, 20, altura);
        conteudo[tamanho - 1] = 42;
        return conteudo;
    }

    private static void escreverInteiro(byte[] destino, int posicao, int valor) {
        destino[posicao] = (byte) (valor >>> 24);
        destino[posicao + 1] = (byte) (valor >>> 16);
        destino[posicao + 2] = (byte) (valor >>> 8);
        destino[posicao + 3] = (byte) valor;
    }

    private String capa(Long mesaId) {
        return "/api/tables/" + mesaId + "/capa";
    }

    private ResultActions enviarCapa(String token, Long mesaId, byte[] conteudo) throws Exception {
        return mockMvc.perform(put(capa(mesaId))
                .header("Authorization", "Bearer " + token)
                .contentType("image/png")
                .content(conteudo));
    }

    @Test
    void deveGuardarSubstituirERemoverACapaDaMesa() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        byte[] primeira = png(800, 1200, 2048);
        byte[] segunda = png(1076, 1600, 4096);

        getComo(mestre.token(), capa(mesaId)).andExpect(status().isNoContent());

        enviarCapa(mestre.token(), mesaId, primeira).andExpect(status().isNoContent());
        enviarCapa(mestre.token(), mesaId, segunda).andExpect(status().isNoContent());

        getComo(mestre.token(), capa(mesaId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(segunda));
        getComo(mestre.token(), "/api/tables/" + mesaId)
                .andExpect(jsonPath("$.capaAtualizadaEm").isNotEmpty());

        deleteComo(mestre.token(), capa(mesaId)).andExpect(status().isNoContent());
        getComo(mestre.token(), capa(mesaId)).andExpect(status().isNoContent());
        getComo(mestre.token(), "/api/tables/" + mesaId)
                .andExpect(jsonPath("$.capaAtualizadaEm").doesNotExist());
    }

    @Test
    void deveMostrarACapaATodosMasSoOMestreDaMesaAltera() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);
        Conta outroMestre = registrar("MESTRE");
        Conta visitante = registrar("JOGADOR");
        byte[] conteudo = png(800, 1200, 1024);

        enviarCapa(mestre.token(), mesaId, conteudo).andExpect(status().isNoContent());

        getComo(visitante.token(), capa(mesaId)).andExpect(status().isOk()).andExpect(content().bytes(conteudo));
        getComo(null, capa(mesaId)).andExpect(status().isUnauthorized());
        enviarCapa(jogador.conta().token(), mesaId, png(800, 1200, 512)).andExpect(status().isForbidden());
        enviarCapa(outroMestre.token(), mesaId, png(800, 1200, 512)).andExpect(status().isForbidden());
        deleteComo(visitante.token(), capa(mesaId)).andExpect(status().isForbidden());
        getComo(visitante.token(), capa(mesaId)).andExpect(content().bytes(conteudo));
    }

    @Test
    void deveRecusarArquivoQueNaoEhImagemOuForaDoFormatoDePoster() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);

        enviarCapa(mestre.token(), mesaId, "<svg></svg>".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isBadRequest());
        enviarCapa(mestre.token(), mesaId, png(1600, 900, 1024)).andExpect(status().isBadRequest());
        enviarCapa(mestre.token(), mesaId, png(800, 1200, 800 * 1024 + 1)).andExpect(status().isBadRequest());
        getComo(mestre.token(), capa(mesaId)).andExpect(status().isNoContent());
    }

    @Test
    void deveApagarACapaJuntoComAMesa() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        enviarCapa(mestre.token(), mesaId, png(800, 1200, 1024)).andExpect(status().isNoContent());

        deleteComo(mestre.token(), "/api/tables/" + mesaId).andExpect(status().is2xxSuccessful());

        Integer capas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM mesa_capas WHERE mesa_id = ?", Integer.class, mesaId);
        assertEquals(0, capas);
    }
}
