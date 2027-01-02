package com.arcana.backend.support.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "capa_denuncias")
public class DenunciaDeCapa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mesa_id", nullable = false)
    private Long mesaId;

    @Column(name = "denunciante_id", nullable = false)
    private Long denuncianteId;

    @Column(name = "capa_atualizada_em", nullable = false)
    private LocalDateTime capaAtualizadaEm;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected DenunciaDeCapa() {}

    public DenunciaDeCapa(Long mesaId, Long denuncianteId, LocalDateTime capaAtualizadaEm, LocalDateTime criadaEm) {
        this.mesaId = mesaId;
        this.denuncianteId = denuncianteId;
        this.capaAtualizadaEm = capaAtualizadaEm;
        this.criadaEm = criadaEm;
    }
}
