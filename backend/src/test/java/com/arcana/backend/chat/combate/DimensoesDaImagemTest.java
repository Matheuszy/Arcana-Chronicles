package com.arcana.backend.chat.combate;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DimensoesDaImagemTest {

    static byte[] webpVp8x(int largura, int altura) {
        byte[] conteudo = new byte[64];
        escrever(conteudo, 0, "RIFF");
        escrever(conteudo, 8, "WEBP");
        escrever(conteudo, 12, "VP8X");
        pequeno(conteudo, 24, largura - 1, 3);
        pequeno(conteudo, 27, altura - 1, 3);
        return conteudo;
    }

    private static void escrever(byte[] conteudo, int inicio, String texto) {
        byte[] bytes = texto.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, conteudo, inicio, bytes.length);
    }

    private static void pequeno(byte[] conteudo, int inicio, int valor, int tamanho) {
        for (int i = 0; i < tamanho; i++) {
            conteudo[inicio + i] = (byte) (valor >> (8 * i));
        }
    }

    private static void grande(byte[] conteudo, int inicio, int valor, int tamanho) {
        for (int i = 0; i < tamanho; i++) {
            conteudo[inicio + tamanho - 1 - i] = (byte) (valor >> (8 * i));
        }
    }

    @Test
    void deveLerOTamanhoDoWebpEstendido() {
        assertEquals(Optional.of(new DimensoesDaImagem(2048, 1536)), DimensoesDaImagem.ler(webpVp8x(2048, 1536)));
    }

    @Test
    void deveLerOTamanhoDoWebpSemPerdas() {
        byte[] conteudo = new byte[64];
        escrever(conteudo, 0, "RIFF");
        escrever(conteudo, 8, "WEBP");
        escrever(conteudo, 12, "VP8L");
        conteudo[20] = 0x2F;
        int bits = (800 - 1) | ((600 - 1) << 14);
        pequeno(conteudo, 21, bits, 4);

        assertEquals(Optional.of(new DimensoesDaImagem(800, 600)), DimensoesDaImagem.ler(conteudo));
    }

    @Test
    void deveLerOTamanhoDoWebpComPerdas() {
        byte[] conteudo = new byte[64];
        escrever(conteudo, 0, "RIFF");
        escrever(conteudo, 8, "WEBP");
        escrever(conteudo, 12, "VP8 ");
        pequeno(conteudo, 26, 1024, 2);
        pequeno(conteudo, 28, 768, 2);

        assertEquals(Optional.of(new DimensoesDaImagem(1024, 768)), DimensoesDaImagem.ler(conteudo));
    }

    @Test
    void deveLerOTamanhoDoPng() {
        byte[] conteudo = new byte[33];
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        System.arraycopy(assinatura, 0, conteudo, 0, assinatura.length);
        escrever(conteudo, 12, "IHDR");
        grande(conteudo, 16, 1920, 4);
        grande(conteudo, 20, 1080, 4);

        assertEquals(Optional.of(new DimensoesDaImagem(1920, 1080)), DimensoesDaImagem.ler(conteudo));
    }

    @Test
    void deveLerOTamanhoDoJpegPulandoOsSegmentosAnteriores() {
        byte[] conteudo = new byte[40];
        conteudo[0] = (byte) 0xFF;
        conteudo[1] = (byte) 0xD8;
        conteudo[2] = (byte) 0xFF;
        conteudo[3] = (byte) 0xE0;
        grande(conteudo, 4, 8, 2);
        conteudo[12] = (byte) 0xFF;
        conteudo[13] = (byte) 0xC0;
        grande(conteudo, 14, 17, 2);
        conteudo[16] = 8;
        grande(conteudo, 17, 900, 2);
        grande(conteudo, 19, 1600, 2);

        assertEquals(Optional.of(new DimensoesDaImagem(1600, 900)), DimensoesDaImagem.ler(conteudo));
    }

    @Test
    void naoDeveInventarTamanhoParaArquivoQueNaoEhImagemOuSemCabecalho() {
        assertEquals(Optional.empty(), DimensoesDaImagem.ler("<svg></svg>".getBytes(StandardCharsets.UTF_8)));
        byte[] webpVazio = new byte[64];
        escrever(webpVazio, 0, "RIFF");
        escrever(webpVazio, 8, "WEBP");
        assertEquals(Optional.empty(), DimensoesDaImagem.ler(webpVazio));
    }
}
