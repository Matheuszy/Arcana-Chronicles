package com.arcana.backend.support.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "suporte_mensagens")
public class MensagemDoChamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chamado_id", nullable = false)
    private Long chamadoId;

    @Column(name = "autor_id")
    private Long autorId;

    @Column(name = "do_suporte", nullable = false)
    private boolean doSuporte;

    @Column(nullable = false, length = 2000)
    private String texto;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected MensagemDoChamado() {}

    public MensagemDoChamado(Long chamadoId, Long autorId, boolean doSuporte, String texto, LocalDateTime criadaEm) {
        this.chamadoId = chamadoId;
        this.autorId = autorId;
        this.doSuporte = doSuporte;
        this.texto = texto;
        this.criadaEm = criadaEm;
    }
}
