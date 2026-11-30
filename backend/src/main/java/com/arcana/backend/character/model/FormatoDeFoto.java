package com.arcana.backend.character.model;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

public enum FormatoDeFoto {
    WEBP("image/webp"),
    PNG("image/png"),
    JPEG("image/jpeg");

    private static final byte[] ASSINATURA_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] ASSINATURA_JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP_NO_CABECALHO = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private final String tipo;

    FormatoDeFoto(String tipo) {
        this.tipo = tipo;
    }

    public String tipo() {
        return tipo;
    }

    public static Optional<FormatoDeFoto> detectar(byte[] conteudo) {
        if (comecaCom(conteudo, 0, ASSINATURA_PNG)) {
            return Optional.of(PNG);
        }
        if (comecaCom(conteudo, 0, ASSINATURA_JPEG)) {
            return Optional.of(JPEG);
        }
        if (comecaCom(conteudo, 0, RIFF) && comecaCom(conteudo, 8, WEBP_NO_CABECALHO)) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    private static boolean comecaCom(byte[] conteudo, int inicio, byte[] assinatura) {
        return conteudo.length >= inicio + assinatura.length
                && Arrays.equals(conteudo, inicio, inicio + assinatura.length, assinatura, 0, assinatura.length);
    }
}
