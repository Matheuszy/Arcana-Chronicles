package com.arcana.backend.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FotoDePerfilIT extends IntegracaoTest {

    private static byte[] imagemPng() {
        byte[] conteudo = new byte[1024];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        System.arraycopy(assinatura, 0, conteudo, 0, assinatura.length);
        conteudo[1023] = 7;
        return conteudo;
    }

    private String foto(Long usuarioId) {
        return "/api/users/" + usuarioId + "/foto";
    }

    private ResultActions enviarFoto(String token, Long usuarioId, byte[] conteudo) throws Exception {
        return mockMvc.perform(put(foto(usuarioId))
                .header("Authorization", "Bearer " + token)
                .contentType("image/png")
                .content(conteudo));
    }

    @Test
    void deveGuardarMostrarParaOutrosERemoverAFotoDePerfil() throws Exception {
        Conta dono = registrar("JOGADOR");
        Conta outro = registrar("JOGADOR");
        byte[] imagem = imagemPng();

        getComo(null, foto(dono.id())).andExpect(status().isUnauthorized());
        getComo(outro.token(), foto(dono.id())).andExpect(status().isNoContent());

        enviarFoto(outro.token(), dono.id(), imagem).andExpect(status().isForbidden());
        enviarFoto(dono.token(), dono.id(), imagem).andExpect(status().isNoContent());

        getComo(outro.token(), foto(dono.id()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(imagem));
        getComo(dono.token(), "/api/users/" + dono.id())
                .andExpect(jsonPath("$.fotoAtualizadaEm").isNotEmpty());

        deleteComo(outro.token(), foto(dono.id())).andExpect(status().isForbidden());
        deleteComo(dono.token(), foto(dono.id())).andExpect(status().isNoContent());
        getComo(outro.token(), foto(dono.id())).andExpect(status().isNoContent());
    }
}
