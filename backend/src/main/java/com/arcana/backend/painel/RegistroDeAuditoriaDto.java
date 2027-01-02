package com.arcana.backend.painel;

import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.RegistroDeAuditoria;
import com.arcana.backend.painel.model.TipoDeAlvo;

import java.time.LocalDateTime;

public record RegistroDeAuditoriaDto(
        Long id,
        String rootUsername,
        AcaoDoPainel acao,
        TipoDeAlvo alvoTipo,
        Long alvoId,
        String alvoDescricao,
        String motivo,
        LocalDateTime criadoEm
) {
    public static RegistroDeAuditoriaDto from(RegistroDeAuditoria registro) {
        return new RegistroDeAuditoriaDto(
                registro.getId(),
                registro.getRootUsername(),
                registro.getAcao(),
                registro.getAlvoTipo(),
                registro.getAlvoId(),
                registro.getAlvoDescricao(),
                registro.getMotivo(),
                registro.getCriadoEm());
    }
}
