package com.arcana.backend.character.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "personagem_fotos")
public class FotoDoPersonagem {

    @Id
    @Column(name = "personagem_id")
    private Long personagemId;

    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false)
    private byte[] conteudo;

    @Column(name = "atualizada_em", nullable = false)
    private LocalDateTime atualizadaEm;

    protected FotoDoPersonagem() {}

    public FotoDoPersonagem(Long personagemId, FormatoDeFoto formato, byte[] conteudo, LocalDateTime atualizadaEm) {
        this.personagemId = personagemId;
        substituir(formato, conteudo, atualizadaEm);
    }

    public void substituir(FormatoDeFoto formato, byte[] conteudo, LocalDateTime atualizadaEm) {
        this.tipo = formato.tipo();
        this.conteudo = conteudo;
        this.atualizadaEm = atualizadaEm;
    }
}
