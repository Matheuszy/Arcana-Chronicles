package com.arcana.backend.chat.combate;

import com.arcana.backend.character.model.FormatoDeFoto;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

public record DimensoesDaImagem(int largura, int altura) {

    public static Optional<DimensoesDaImagem> ler(byte[] conteudo) {
        return FormatoDeFoto.detectar(conteudo).flatMap(formato -> switch (formato) {
            case PNG -> doPng(conteudo);
            case JPEG -> doJpeg(conteudo);
            case WEBP -> doWebp(conteudo);
        }).filter(dimensoes -> dimensoes.largura() > 0 && dimensoes.altura() > 0);
    }

    private static Optional<DimensoesDaImagem> doPng(byte[] conteudo) {
        if (conteudo.length < 24 || !"IHDR".equals(texto(conteudo, 12, 4))) {
            return Optional.empty();
        }
        return Optional.of(new DimensoesDaImagem(inteiroGrande(conteudo, 16, 4), inteiroGrande(conteudo, 20, 4)));
    }

    private static Optional<DimensoesDaImagem> doJpeg(byte[] conteudo) {
        int posicao = 2;
        while (posicao + 9 < conteudo.length) {
            if ((conteudo[posicao] & 0xFF) != 0xFF) {
                return Optional.empty();
            }
            int marcador = conteudo[posicao + 1] & 0xFF;
            if (marcador == 0xFF) {
                posicao++;
                continue;
            }
            int tamanhoDoSegmento = inteiroGrande(conteudo, posicao + 2, 2);
            if (ehInicioDeQuadro(marcador)) {
                return Optional.of(new DimensoesDaImagem(inteiroGrande(conteudo, posicao + 7, 2),
                        inteiroGrande(conteudo, posicao + 5, 2)));
            }
            if (tamanhoDoSegmento < 2) {
                return Optional.empty();
            }
            posicao += 2 + tamanhoDoSegmento;
        }
        return Optional.empty();
    }

    private static boolean ehInicioDeQuadro(int marcador) {
        return marcador >= 0xC0 && marcador <= 0xCF && marcador != 0xC4 && marcador != 0xC8 && marcador != 0xCC;
    }

    private static Optional<DimensoesDaImagem> doWebp(byte[] conteudo) {
        if (conteudo.length < 30) {
            return Optional.empty();
        }
        return switch (texto(conteudo, 12, 4)) {
            case "VP8X" -> Optional.of(new DimensoesDaImagem(1 + inteiroPequeno(conteudo, 24, 3),
                    1 + inteiroPequeno(conteudo, 27, 3)));
            case "VP8L" -> {
                int b0 = conteudo[21] & 0xFF;
                int b1 = conteudo[22] & 0xFF;
                int b2 = conteudo[23] & 0xFF;
                int b3 = conteudo[24] & 0xFF;
                yield Optional.of(new DimensoesDaImagem(1 + (((b1 & 0x3F) << 8) | b0),
                        1 + (((b3 & 0x0F) << 10) | (b2 << 2) | ((b1 & 0xC0) >> 6))));
            }
            case "VP8 " -> Optional.of(new DimensoesDaImagem(inteiroPequeno(conteudo, 26, 2) & 0x3FFF,
                    inteiroPequeno(conteudo, 28, 2) & 0x3FFF));
            default -> Optional.empty();
        };
    }

    private static String texto(byte[] conteudo, int inicio, int tamanho) {
        return new String(conteudo, inicio, tamanho, StandardCharsets.US_ASCII);
    }

    private static int inteiroGrande(byte[] conteudo, int inicio, int tamanho) {
        int valor = 0;
        for (int i = 0; i < tamanho; i++) {
            valor = (valor << 8) | (conteudo[inicio + i] & 0xFF);
        }
        return valor;
    }

    private static int inteiroPequeno(byte[] conteudo, int inicio, int tamanho) {
        int valor = 0;
        for (int i = tamanho - 1; i >= 0; i--) {
            valor = (valor << 8) | (conteudo[inicio + i] & 0xFF);
        }
        return valor;
    }
}
