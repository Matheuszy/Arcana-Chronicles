package com.arcana.backend.user.dto.response;

import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;

public record UnificacaoPendenteDto(ContaDoPar contaAtual, ContaDoPar outraConta) {

    public record ContaDoPar(String username, PapelUsuario papel) {

        static ContaDoPar de(Usuario usuario) {
            return new ContaDoPar(usuario.getUsername(), usuario.getPapel());
        }
    }

    public static UnificacaoPendenteDto entre(Usuario contaAtual, Usuario outraConta) {
        return new UnificacaoPendenteDto(ContaDoPar.de(contaAtual), ContaDoPar.de(outraConta));
    }
}
