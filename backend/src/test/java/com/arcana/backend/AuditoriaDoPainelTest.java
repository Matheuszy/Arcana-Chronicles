package com.arcana.backend;

import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.RegistroDeAuditoria;
import com.arcana.backend.painel.model.TipoDeAlvo;
import com.arcana.backend.painel.repository.RegistroDeAuditoriaRepository;
import com.arcana.backend.painel.service.AuditoriaDoPainel;
import com.arcana.backend.user.model.Usuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditoriaDoPainelTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 1, 2, 12, 0);

    @Mock
    private RegistroDeAuditoriaRepository repository;

    @Test
    void deveGuardarQuemFezOQueQuandoECortarTextosLongosDemais() {
        AuditoriaDoPainel auditoria = new AuditoriaDoPainel(repository,
                Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        Usuario root = new Usuario("guardiao", "guardiao@arcana.test", "hash");
        root.setId(1L);

        auditoria.registrar(root, AcaoDoPainel.REMOVER_CAPA, TipoDeAlvo.MESA, 30L, "d".repeat(300), "m".repeat(600));

        ArgumentCaptor<RegistroDeAuditoria> salvo = ArgumentCaptor.forClass(RegistroDeAuditoria.class);
        verify(repository).save(salvo.capture());
        RegistroDeAuditoria registro = salvo.getValue();
        assertEquals(1L, registro.getRootId());
        assertEquals("guardiao", registro.getRootUsername());
        assertEquals(AcaoDoPainel.REMOVER_CAPA, registro.getAcao());
        assertEquals(30L, registro.getAlvoId());
        assertEquals(200, registro.getAlvoDescricao().length());
        assertEquals(500, registro.getMotivo().length());
        assertEquals(AGORA, registro.getCriadoEm());
    }
}
