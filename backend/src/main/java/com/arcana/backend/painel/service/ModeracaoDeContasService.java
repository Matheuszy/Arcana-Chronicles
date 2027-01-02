package com.arcana.backend.painel.service;

import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.TipoDeAlvo;
import com.arcana.backend.user.AcessoDaContaRevogadoEvent;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import com.arcana.backend.user.service.AcessoRoot;
import com.arcana.backend.user.service.UsuarioService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ModeracaoDeContasService {

    static final String AVISO_DE_SUSPENSAO = "Sua conta foi suspensa pela equipe do Arcana.";
    static final String AVISO_DE_EXCLUSAO = "Sua conta foi excluída pela equipe do Arcana.";

    private final UsuarioRepositorie usuarioRepositorie;
    private final UsuarioService usuarioService;
    private final AcessoRoot acessoRoot;
    private final AuditoriaDoPainel auditoria;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public ModeracaoDeContasService(UsuarioRepositorie usuarioRepositorie, UsuarioService usuarioService,
                                    AcessoRoot acessoRoot, AuditoriaDoPainel auditoria,
                                    ApplicationEventPublisher eventPublisher, Clock clock) {
        this.usuarioRepositorie = usuarioRepositorie;
        this.usuarioService = usuarioService;
        this.acessoRoot = acessoRoot;
        this.auditoria = auditoria;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public void suspender(Usuario root, Long usuarioId, String motivo, Integer dias) {
        acessoRoot.exigirRoot(root);
        Usuario alvo = alvoModeravel(root, usuarioId, "suspender");
        LocalDateTime agora = LocalDateTime.now(clock);
        LocalDateTime ate = dias == null ? null : agora.plusDays(dias);
        alvo.suspender(motivo, ate, agora);
        usuarioRepositorie.save(alvo);
        eventPublisher.publishEvent(new AcessoDaContaRevogadoEvent(alvo.getId(), AVISO_DE_SUSPENSAO));
        String prazo = dias == null ? "por tempo indeterminado" : "por " + dias + (dias == 1 ? " dia" : " dias");
        auditoria.registrar(root, AcaoDoPainel.SUSPENDER_CONTA, TipoDeAlvo.USUARIO, alvo.getId(),
                alvo.getUsername(), motivo + " (" + prazo + ")");
    }

    @Transactional
    public void reativar(Usuario root, Long usuarioId) {
        acessoRoot.exigirRoot(root);
        Usuario alvo = exigirUsuario(usuarioId);
        if (alvo.getSuspensaEm() == null) {
            throw new RegraDeNegocioException("Esta conta não está suspensa.");
        }
        alvo.reativar();
        usuarioRepositorie.save(alvo);
        auditoria.registrar(root, AcaoDoPainel.REATIVAR_CONTA, TipoDeAlvo.USUARIO, alvo.getId(),
                alvo.getUsername(), null);
    }

    @Transactional
    public void excluir(Usuario root, Long usuarioId, String motivo, String confirmacao) {
        acessoRoot.exigirRoot(root);
        Usuario alvo = alvoModeravel(root, usuarioId, "excluir");
        if (!alvo.getUsername().equals(confirmacao == null ? null : confirmacao.trim())) {
            throw new IllegalArgumentException("Digite o username exato da conta para confirmar a exclusão.");
        }
        eventPublisher.publishEvent(new AcessoDaContaRevogadoEvent(alvo.getId(), AVISO_DE_EXCLUSAO));
        usuarioService.excluirConta(alvo.getId());
        auditoria.registrar(root, AcaoDoPainel.EXCLUIR_CONTA, TipoDeAlvo.USUARIO, alvo.getId(),
                alvo.getUsername(), motivo);
    }

    private Usuario alvoModeravel(Usuario root, Long usuarioId, String acao) {
        Usuario alvo = exigirUsuario(usuarioId);
        if (alvo.getId().equals(root.getId())) {
            throw new IllegalArgumentException("Você não pode " + acao + " a própria conta.");
        }
        if (acessoRoot.ehRoot(alvo)) {
            throw new RegraDeNegocioException("Contas root não podem ser moderadas pelo painel.");
        }
        return alvo;
    }

    private Usuario exigirUsuario(Long usuarioId) {
        return usuarioRepositorie.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }
}
