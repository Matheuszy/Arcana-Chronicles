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

class FotoDoPersonagemIT extends IntegracaoTest {

    private static byte[] imagemWebp(int tamanho) {
        byte[] conteudo = new byte[tamanho];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 0, 4);
        System.arraycopy("WEBP".getBytes(StandardCharsets.US_ASCII), 0, conteudo, 8, 4);
        conteudo[tamanho - 1] = 42;
        return conteudo;
    }

    private String foto(Long personagemId) {
        return "/api/characters/" + personagemId + "/foto";
    }

    private ResultActions enviarFoto(String token, Long personagemId, byte[] conteudo) throws Exception {
        return mockMvc.perform(put(foto(personagemId))
                .header("Authorization", "Bearer " + token)
                .contentType("image/webp")
                .content(conteudo));
    }

    @Test
    void deveGuardarSubstituirERemoverAFotoDoPersonagem() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long personagemId = criarPersonagem(dono, "PLAYER");
        byte[] primeira = imagemWebp(2048);
        byte[] segunda = imagemWebp(4096);

        getComo(dono.token(), foto(personagemId)).andExpect(status().isNoContent());

        enviarFoto(dono.token(), personagemId, primeira).andExpect(status().isNoContent());
        enviarFoto(dono.token(), personagemId, segunda).andExpect(status().isNoContent());

        getComo(dono.token(), foto(personagemId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.parseMediaType("image/webp")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(segunda));

        getComo(dono.token(), "/api/characters")
                .andExpect(jsonPath("$[0].fotoAtualizadaEm").isNotEmpty());

        deleteComo(dono.token(), foto(personagemId)).andExpect(status().isNoContent());
        getComo(dono.token(), foto(personagemId)).andExpect(status().isNoContent());
        getComo(dono.token(), "/api/characters")
                .andExpect(jsonPath("$[0].fotoAtualizadaEm").doesNotExist());
    }

    @Test
    void deveRecusarArquivoQueNaoEhImagemOuGrandeDemais() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long personagemId = criarPersonagem(dono, "PLAYER");

        enviarFoto(dono.token(), personagemId, "<svg></svg>".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isBadRequest());
        enviarFoto(dono.token(), personagemId, imagemWebp(200 * 1024 + 1)).andExpect(status().isBadRequest());
        getComo(dono.token(), foto(personagemId)).andExpect(status().isNoContent());
    }

    @Test
    void deveLiberarAFotoParaQuemParticipaDaMesaMasSoODonoAltera() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa aria = jogadorAceitoNaMesa(mestre, mesaId);
        JogadorNaMesa brom = jogadorAceitoNaMesa(mestre, mesaId);
        byte[] conteudo = imagemWebp(1024);
        String fotoNaMesa = "/api/tables/" + mesaId + "/fichas/" + aria.personagemId() + "/foto";

        enviarFoto(aria.conta().token(), aria.personagemId(), conteudo).andExpect(status().isNoContent());

        getComo(mestre.token(), fotoNaMesa).andExpect(status().isOk()).andExpect(content().bytes(conteudo));
        getComo(brom.conta().token(), fotoNaMesa).andExpect(status().isOk()).andExpect(content().bytes(conteudo));
        getComo(registrar("JOGADOR").token(), fotoNaMesa).andExpect(status().isForbidden());
        getComo(brom.conta().token(), foto(aria.personagemId())).andExpect(status().isForbidden());
        enviarFoto(brom.conta().token(), aria.personagemId(), imagemWebp(512)).andExpect(status().isForbidden());
        deleteComo(brom.conta().token(), foto(aria.personagemId())).andExpect(status().isForbidden());
        getComo(null, foto(aria.personagemId())).andExpect(status().isUnauthorized());
        getComo(aria.conta().token(), foto(aria.personagemId())).andExpect(content().bytes(conteudo));
    }

    @Test
    void deveApagarAFotoJuntoComOPersonagem() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long personagemId = criarPersonagem(dono, "PLAYER");
        enviarFoto(dono.token(), personagemId, imagemWebp(1024)).andExpect(status().isNoContent());

        deleteComo(dono.token(), "/api/characters/" + personagemId).andExpect(status().is2xxSuccessful());

        Integer fotos = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM personagem_fotos WHERE personagem_id = ?", Integer.class, personagemId);
        assertEquals(0, fotos);
    }
}
