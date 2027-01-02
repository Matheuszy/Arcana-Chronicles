package com.arcana.backend.support.service;

import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.TipoDeAlvo;
import com.arcana.backend.painel.service.AuditoriaDoPainel;
import com.arcana.backend.support.ChamadoDetalheDto;
import com.arcana.backend.support.ChamadoResumoDto;
import com.arcana.backend.support.ContagemDeChamadosDto;
import com.arcana.backend.support.MensagemDoChamadoDto;
import com.arcana.backend.support.NovoChamadoRequestDto;
import com.arcana.backend.support.model.CategoriaChamado;
import com.arcana.backend.support.model.Chamado;
import com.arcana.backend.support.model.DecisaoCapa;
import com.arcana.backend.support.model.DenunciaDeCapa;
import com.arcana.backend.support.model.MensagemDoChamado;
import com.arcana.backend.support.model.StatusChamado;
import com.arcana.backend.support.repository.ChamadoRepository;
import com.arcana.backend.support.repository.DenunciaDeCapaRepository;
import com.arcana.backend.support.repository.MensagemDoChamadoRepository;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.service.CapaDaMesaService;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import com.arcana.backend.user.service.AcessoRoot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SuporteService {

    public static final int MAXIMO_DE_CHAMADOS_EM_ABERTO = 5;
    public static final String NOME_DA_EQUIPE = "Equipe Arcana";
    static final String NOME_DE_CONTA_REMOVIDA = "Conta removida";

    private final ChamadoRepository chamadoRepository;
    private final MensagemDoChamadoRepository mensagemRepository;
    private final DenunciaDeCapaRepository denunciaRepository;
    private final CapaDaMesaService capaDaMesaService;
    private final MesaRepository mesaRepository;
    private final UsuarioRepositorie usuarioRepository;
    private final AcessoRoot acessoRoot;
    private final AuditoriaDoPainel auditoria;
    private final Clock clock;

    public SuporteService(ChamadoRepository chamadoRepository,
                          MensagemDoChamadoRepository mensagemRepository,
                          DenunciaDeCapaRepository denunciaRepository,
                          CapaDaMesaService capaDaMesaService,
                          MesaRepository mesaRepository,
                          UsuarioRepositorie usuarioRepository,
                          AcessoRoot acessoRoot,
                          AuditoriaDoPainel auditoria,
                          Clock clock) {
        this.chamadoRepository = chamadoRepository;
        this.mensagemRepository = mensagemRepository;
        this.denunciaRepository = denunciaRepository;
        this.capaDaMesaService = capaDaMesaService;
        this.mesaRepository = mesaRepository;
        this.usuarioRepository = usuarioRepository;
        this.acessoRoot = acessoRoot;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    @Transactional
    public ChamadoDetalheDto abrir(Usuario autor, NovoChamadoRequestDto pedido) {
        if (pedido.categoria() == CategoriaChamado.DENUNCIA_CAPA) {
            throw new IllegalArgumentException("Para denunciar uma capa, use o botão no card da mesa.");
        }
        exigirVagaParaNovoChamado(autor.getId());
        LocalDateTime agora = LocalDateTime.now(clock);
        Chamado chamado = chamadoRepository.save(
                new Chamado(autor.getId(), pedido.categoria(), pedido.assunto(), null, agora));
        mensagemRepository.save(new MensagemDoChamado(chamado.getId(), autor.getId(), false, pedido.mensagem(), agora));
        return detalhe(chamado, autor);
    }

    @Transactional(readOnly = true)
    public List<ChamadoResumoDto> meus(Usuario autor) {
        return chamadoRepository.findByAutorIdOrderByAtualizadoEmDesc(autor.getId()).stream()
                .map(chamado -> ChamadoResumoDto.from(chamado, autor.getUsername()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ChamadoDetalheDto detalhar(Long chamadoId, Usuario usuario) {
        return detalhe(chamadoVisivel(chamadoId, usuario), usuario);
    }

    @Transactional
    public ChamadoDetalheDto responder(Long chamadoId, Usuario usuario, String texto) {
        Chamado chamado = chamadoVisivel(chamadoId, usuario);
        boolean respostaDaEquipe = !chamado.getAutorId().equals(usuario.getId());
        LocalDateTime agora = LocalDateTime.now(clock);
        mensagemRepository.save(new MensagemDoChamado(chamado.getId(), usuario.getId(), respostaDaEquipe, texto, agora));
        if (respostaDaEquipe && chamado.getStatus() == StatusChamado.ABERTO) {
            chamado.mudarStatus(StatusChamado.EM_ANDAMENTO, agora);
        } else if (!respostaDaEquipe && chamado.getStatus() == StatusChamado.RESOLVIDO) {
            chamado.mudarStatus(StatusChamado.ABERTO, agora);
        } else {
            chamado.registrarAtividade(agora);
        }
        chamadoRepository.save(chamado);
        return detalhe(chamado, usuario);
    }

    @Transactional
    public ChamadoResumoDto denunciarCapa(Long mesaId, Usuario denunciante, String motivo) {
        exigirVagaParaNovoChamado(denunciante.getId());
        Mesa mesa = mesaRepository.findById(mesaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Mesa não encontrada."));
        LocalDateTime capaAtualizadaEm = capaDaMesaService.ocultarPorDenuncia(mesaId, denunciante.getId());
        if (denunciaRepository.existsByMesaIdAndDenuncianteIdAndCapaAtualizadaEm(
                mesaId, denunciante.getId(), capaAtualizadaEm)) {
            throw new RegraDeNegocioException("Você já denunciou esta capa. A equipe está analisando.");
        }
        LocalDateTime agora = LocalDateTime.now(clock);
        denunciaRepository.save(new DenunciaDeCapa(mesaId, denunciante.getId(), capaAtualizadaEm, agora));
        Chamado chamado = chamadoRepository.save(new Chamado(denunciante.getId(), CategoriaChamado.DENUNCIA_CAPA,
                assuntoDaDenuncia(mesa), mesaId, agora));
        String texto = motivo == null || motivo.isBlank() ? "Capa denunciada sem comentário." : motivo;
        mensagemRepository.save(new MensagemDoChamado(chamado.getId(), denunciante.getId(), false, texto, agora));
        return ChamadoResumoDto.from(chamado, denunciante.getUsername());
    }

    @Transactional(readOnly = true)
    public List<ChamadoResumoDto> listarNoPainel(Usuario root, StatusChamado status, CategoriaChamado categoria) {
        acessoRoot.exigirRoot(root);
        Set<StatusChamado> filtroDeStatus = status == null ? EnumSet.allOf(StatusChamado.class) : EnumSet.of(status);
        Set<CategoriaChamado> filtroDeCategoria =
                categoria == null ? EnumSet.allOf(CategoriaChamado.class) : EnumSet.of(categoria);
        List<Chamado> chamados = chamadoRepository
                .findByStatusInAndCategoriaInOrderByAtualizadoEmDesc(filtroDeStatus, filtroDeCategoria);
        Map<Long, String> nomes = nomesDosUsuarios(chamados.stream().map(Chamado::getAutorId).toList());
        return chamados.stream()
                .map(chamado -> ChamadoResumoDto.from(chamado, nomeOuContaRemovida(nomes, chamado.getAutorId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ContagemDeChamadosDto contarAbertos(Usuario root) {
        acessoRoot.exigirRoot(root);
        return new ContagemDeChamadosDto(chamadoRepository.countByStatus(StatusChamado.ABERTO));
    }

    @Transactional
    public ChamadoDetalheDto alterarStatus(Long chamadoId, Usuario root, StatusChamado novoStatus) {
        acessoRoot.exigirRoot(root);
        Chamado chamado = exigirChamado(chamadoId);
        if (chamado.aguardandoDecisaoDaCapa() && novoStatus == StatusChamado.RESOLVIDO) {
            throw new RegraDeNegocioException("Decida se a capa fica ou sai antes de resolver esta denúncia.");
        }
        StatusChamado statusAnterior = chamado.getStatus();
        chamado.mudarStatus(novoStatus, LocalDateTime.now(clock));
        chamadoRepository.save(chamado);
        auditoria.registrar(root, AcaoDoPainel.ALTERAR_STATUS_CHAMADO, TipoDeAlvo.CHAMADO, chamado.getId(),
                "Chamado #" + chamado.getId() + " \"" + chamado.getAssunto() + "\"",
                statusAnterior + " → " + novoStatus);
        return detalhe(chamado, root);
    }

    @Transactional
    public ChamadoDetalheDto decidirCapa(Long chamadoId, Usuario root, DecisaoCapa decisao) {
        acessoRoot.exigirRoot(root);
        Chamado chamado = exigirChamado(chamadoId);
        if (!chamado.aguardandoDecisaoDaCapa()) {
            throw new RegraDeNegocioException("Esta denúncia não está aguardando decisão sobre a capa.");
        }
        Long mesaId = chamado.getMesaId();
        if (decisao == DecisaoCapa.MANTIDA) {
            capaDaMesaService.liberarAposAnalise(mesaId);
        } else {
            capaDaMesaService.removerAposAnalise(mesaId);
        }
        encerrarDenunciasPendentesDaCapa(mesaId, root, decisao);
        auditoria.registrar(root,
                decisao == DecisaoCapa.MANTIDA ? AcaoDoPainel.MANTER_CAPA : AcaoDoPainel.REMOVER_CAPA,
                TipoDeAlvo.MESA, mesaId, chamado.getAssunto(), "Denúncia no chamado #" + chamado.getId());
        return detalhe(exigirChamado(chamadoId), root);
    }

    @Transactional
    public void encerrarDenunciasPendentesDaCapa(Long mesaId, Usuario root, DecisaoCapa decisao) {
        acessoRoot.exigirRoot(root);
        LocalDateTime agora = LocalDateTime.now(clock);
        String aviso = decisao == DecisaoCapa.MANTIDA
                ? "Analisamos a capa e ela não viola as regras do Arcana, então voltou a aparecer. Obrigado por avisar."
                : "Analisamos a capa e ela foi removida por violar as regras do Arcana. Obrigado por avisar.";
        for (Chamado pendente : chamadoRepository
                .findByMesaIdAndCategoriaAndDecisaoCapaIsNull(mesaId, CategoriaChamado.DENUNCIA_CAPA)) {
            pendente.decidirCapa(decisao, agora);
            chamadoRepository.save(pendente);
            mensagemRepository.save(new MensagemDoChamado(pendente.getId(), root.getId(), true, aviso, agora));
        }
    }

    private void exigirVagaParaNovoChamado(Long autorId) {
        if (chamadoRepository.countByAutorIdAndStatusNot(autorId, StatusChamado.RESOLVIDO)
                >= MAXIMO_DE_CHAMADOS_EM_ABERTO) {
            throw new RegraDeNegocioException("Você já tem " + MAXIMO_DE_CHAMADOS_EM_ABERTO
                    + " chamados em aberto. Aguarde a equipe responder antes de abrir outro.");
        }
    }

    private String assuntoDaDenuncia(Mesa mesa) {
        String assunto = "Capa da mesa \"" + mesa.getName() + "\"";
        return assunto.length() <= 120 ? assunto : assunto.substring(0, 119) + "…";
    }

    private Chamado exigirChamado(Long chamadoId) {
        return chamadoRepository.findById(chamadoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado não encontrado."));
    }

    private Chamado chamadoVisivel(Long chamadoId, Usuario usuario) {
        Chamado chamado = exigirChamado(chamadoId);
        if (!chamado.getAutorId().equals(usuario.getId()) && !acessoRoot.ehRoot(usuario)) {
            throw new RecursoNaoEncontradoException("Chamado não encontrado.");
        }
        return chamado;
    }

    private ChamadoDetalheDto detalhe(Chamado chamado, Usuario leitor) {
        List<MensagemDoChamado> mensagens = mensagemRepository.findByChamadoIdOrderByCriadaEmAscIdAsc(chamado.getId());
        List<Long> autores = mensagens.stream().map(MensagemDoChamado::getAutorId).collect(Collectors.toList());
        autores.add(chamado.getAutorId());
        Map<Long, String> nomes = nomesDosUsuarios(autores);
        List<MensagemDoChamadoDto> conversa = mensagens.stream()
                .map(mensagem -> new MensagemDoChamadoDto(
                        mensagem.getId(),
                        mensagem.isDoSuporte() ? NOME_DA_EQUIPE : nomeOuContaRemovida(nomes, mensagem.getAutorId()),
                        mensagem.isDoSuporte(),
                        Objects.equals(mensagem.getAutorId(), leitor.getId()),
                        mensagem.getTexto(),
                        mensagem.getCriadaEm()))
                .toList();
        return new ChamadoDetalheDto(
                ChamadoResumoDto.from(chamado, nomeOuContaRemovida(nomes, chamado.getAutorId())), conversa);
    }

    private Map<Long, String> nomesDosUsuarios(Collection<Long> ids) {
        Set<Long> existentes = ids.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (existentes.isEmpty()) {
            return Map.of();
        }
        return usuarioRepository.findAllById(existentes).stream()
                .collect(Collectors.toMap(Usuario::getId, Usuario::getUsername, (primeiro, segundo) -> primeiro));
    }

    private String nomeOuContaRemovida(Map<Long, String> nomes, Long usuarioId) {
        if (usuarioId == null) {
            return NOME_DE_CONTA_REMOVIDA;
        }
        return nomes.getOrDefault(usuarioId, NOME_DE_CONTA_REMOVIDA);
    }
}
