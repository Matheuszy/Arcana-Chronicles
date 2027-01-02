package com.arcana.backend.chat.model;

public enum Canal {
    CONVERSA,
    ROLAGENS,
    IMAGENS,
    SEGREDO;

    public static Canal doTipo(ChatMessage.Type tipo) {
        return switch (tipo) {
            case ROLAGEM, REACAO -> ROLAGENS;
            case IMAGEM -> IMAGENS;
            case TEXTO_SECRETO -> SEGREDO;
            default -> CONVERSA;
        };
    }
}
