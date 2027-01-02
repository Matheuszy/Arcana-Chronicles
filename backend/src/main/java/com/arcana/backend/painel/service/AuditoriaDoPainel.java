package com.arcana.backend.painel.service;

import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.RegistroDeAuditoria;
import com.arcana.backend.painel.model.TipoDeAlvo;
import com.arcana.backend.painel.repository.RegistroDeAuditoriaRepository;
import com.arcana.backend.user.model.Usuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class AuditoriaDoPainel {

    private static final int LIMITE_DA_DESCRICAO = 200;
    private static final int LIMITE_DO_MOTIVO = 500;

    private final RegistroDeAuditoriaRepository repository;
    private final Clock clock;

    public AuditoriaDoPainel(RegistroDeAuditoriaRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public void registrar(Usuario root, AcaoDoPainel acao, TipoDeAlvo alvoTipo, Long alvoId, String alvoDescricao,
                          String motivo) {
        repository.save(new RegistroDeAuditoria(root.getId(), root.getUsername(), acao, alvoTipo, alvoId,
                limitar(alvoDescricao, LIMITE_DA_DESCRICAO), limitar(motivo, LIMITE_DO_MOTIVO),
                LocalDateTime.now(clock)));
    }

    private static String limitar(String texto, int limite) {
        if (texto == null || texto.length() <= limite) {
            return texto;
        }
        return texto.substring(0, limite - 1) + "…";
    }
}
