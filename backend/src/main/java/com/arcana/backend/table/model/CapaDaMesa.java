package com.arcana.backend.table.model;

import com.arcana.backend.character.model.FormatoDeFoto;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "mesa_capas")
public class CapaDaMesa {

    @Id
    @Column(name = "mesa_id")
    private Long mesaId;

    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false)
    private byte[] conteudo;

    @Column(name = "largura_px", nullable = false)
    private int larguraPx;

    @Column(name = "altura_px", nullable = false)
    private int alturaPx;

    @Column(name = "atualizada_em", nullable = false)
    private LocalDateTime atualizadaEm;

    @Column(name = "oculta_por_denuncia", nullable = false)
    private boolean ocultaPorDenuncia;

    protected CapaDaMesa() {}

    public CapaDaMesa(Long mesaId, FormatoDeFoto formato, byte[] conteudo, int larguraPx, int alturaPx,
                      LocalDateTime atualizadaEm) {
        this.mesaId = mesaId;
        substituir(formato, conteudo, larguraPx, alturaPx, atualizadaEm);
    }

    public void substituir(FormatoDeFoto formato, byte[] conteudo, int larguraPx, int alturaPx,
                           LocalDateTime atualizadaEm) {
        this.tipo = formato.tipo();
        this.conteudo = conteudo;
        this.larguraPx = larguraPx;
        this.alturaPx = alturaPx;
        this.atualizadaEm = atualizadaEm;
    }

    public void ocultarPorDenuncia() {
        this.ocultaPorDenuncia = true;
    }

    public void liberar() {
        this.ocultaPorDenuncia = false;
    }
}
