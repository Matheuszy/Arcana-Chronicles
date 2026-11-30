package com.arcana.backend.user.model;

import com.arcana.backend.character.model.FormatoDeFoto;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "usuario_fotos")
public class FotoDePerfil {

    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false)
    private byte[] conteudo;

    @Column(name = "atualizada_em", nullable = false)
    private LocalDateTime atualizadaEm;

    protected FotoDePerfil() {}

    public FotoDePerfil(Long usuarioId, FormatoDeFoto formato, byte[] conteudo, LocalDateTime atualizadaEm) {
        this.usuarioId = usuarioId;
        substituir(formato, conteudo, atualizadaEm);
    }

    public void substituir(FormatoDeFoto formato, byte[] conteudo, LocalDateTime atualizadaEm) {
        this.tipo = formato.tipo();
        this.conteudo = conteudo;
        this.atualizadaEm = atualizadaEm;
    }
}
