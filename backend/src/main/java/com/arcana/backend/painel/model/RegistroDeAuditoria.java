package com.arcana.backend.painel.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "painel_auditoria")
public class RegistroDeAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "root_id")
    private Long rootId;

    @Column(name = "root_username", nullable = false, length = 100)
    private String rootUsername;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AcaoDoPainel acao;

    @Enumerated(EnumType.STRING)
    @Column(name = "alvo_tipo", nullable = false, length = 20)
    private TipoDeAlvo alvoTipo;

    @Column(name = "alvo_id")
    private Long alvoId;

    @Column(name = "alvo_descricao", nullable = false, length = 200)
    private String alvoDescricao;

    @Column(length = 500)
    private String motivo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected RegistroDeAuditoria() {}

    public RegistroDeAuditoria(Long rootId, String rootUsername, AcaoDoPainel acao, TipoDeAlvo alvoTipo, Long alvoId,
                               String alvoDescricao, String motivo, LocalDateTime criadoEm) {
        this.rootId = rootId;
        this.rootUsername = rootUsername;
        this.acao = acao;
        this.alvoTipo = alvoTipo;
        this.alvoId = alvoId;
        this.alvoDescricao = alvoDescricao;
        this.motivo = motivo;
        this.criadoEm = criadoEm;
    }
}
