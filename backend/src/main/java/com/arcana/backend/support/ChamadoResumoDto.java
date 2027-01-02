package com.arcana.backend.support;

import com.arcana.backend.support.model.CategoriaChamado;
import com.arcana.backend.support.model.Chamado;
import com.arcana.backend.support.model.DecisaoCapa;
import com.arcana.backend.support.model.StatusChamado;

import java.time.LocalDateTime;

public record ChamadoResumoDto(
        Long id,
        CategoriaChamado categoria,
        String assunto,
        StatusChamado status,
        Long mesaId,
        String autorNome,
        DecisaoCapa decisaoCapa,
        boolean aguardandoDecisaoDaCapa,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static ChamadoResumoDto from(Chamado chamado, String autorNome) {
        return new ChamadoResumoDto(
                chamado.getId(),
                chamado.getCategoria(),
                chamado.getAssunto(),
                chamado.getStatus(),
                chamado.getMesaId(),
                autorNome,
                chamado.getDecisaoCapa(),
                chamado.aguardandoDecisaoDaCapa(),
                chamado.getCriadoEm(),
                chamado.getAtualizadoEm());
    }
}
