package com.arcana.backend.support.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "suporte_chamados")
public class Chamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "autor_id", nullable = false)
    private Long autorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaChamado categoria;

    @Column(nullable = false, length = 120)
    private String assunto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusChamado status;

    @Column(name = "mesa_id")
    private Long mesaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "decisao_capa", length = 20)
    private DecisaoCapa decisaoCapa;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected Chamado() {}

    public Chamado(Long autorId, CategoriaChamado categoria, String assunto, Long mesaId, LocalDateTime agora) {
        this.autorId = autorId;
        this.categoria = categoria;
        this.assunto = assunto;
        this.mesaId = mesaId;
        this.status = StatusChamado.ABERTO;
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    public boolean aguardandoDecisaoDaCapa() {
        return categoria == CategoriaChamado.DENUNCIA_CAPA && decisaoCapa == null && mesaId != null;
    }

    public void mudarStatus(StatusChamado novoStatus, LocalDateTime agora) {
        this.status = novoStatus;
        this.atualizadoEm = agora;
    }

    public void registrarAtividade(LocalDateTime agora) {
        this.atualizadoEm = agora;
    }

    public void decidirCapa(DecisaoCapa decisao, LocalDateTime agora) {
        this.decisaoCapa = decisao;
        mudarStatus(StatusChamado.RESOLVIDO, agora);
    }
}
