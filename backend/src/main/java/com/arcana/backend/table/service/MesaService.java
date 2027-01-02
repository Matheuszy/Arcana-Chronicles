package com.arcana.backend.table.service;

import com.arcana.backend.character.FotoDoPersonagemDto;
import com.arcana.backend.character.PersonagemResponseDto;
import com.arcana.backend.character.RolagemDeFichaDto;
import com.arcana.backend.character.model.Personagem;
import com.arcana.backend.character.model.TipoJogador;
import com.arcana.backend.character.repository.PersonagemRepository;
import com.arcana.backend.character.repository.RolagemDeFichaRepository;
import com.arcana.backend.character.service.FotoDoPersonagemService;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.presence.NotificacaoDeUsuarioEvent;
import com.arcana.backend.presence.model.MensagemDoCanal;
import com.arcana.backend.presence.model.TipoMensagemDoCanal;
import com.arcana.backend.table.AcessoMesaDto;
import com.arcana.backend.table.EstadoDaCapa;
import com.arcana.backend.table.AlvoDeStatus;
import com.arcana.backend.table.FichaDeParticipante;
import com.arcana.backend.table.MesaRequestDto;
import com.arcana.backend.table.MesaResponseDto;
import com.arcana.backend.table.MesaStatusAlteradoEvent;
import com.arcana.backend.table.SessaoEncerradaPelaModeracaoEvent;
import com.arcana.backend.table.ParticipanteRemovidoEvent;
import com.arcana.backend.table.ParticipantesAlteradosEvent;
import com.arcana.backend.table.SessoesAtivasDeMesa;
import com.arcana.backend.table.SolicitacaoEntradaResponseDto;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.model.Participante;
import com.arcana.backend.table.model.SolicitacaoEntrada;
import com.arcana.backend.table.model.StatusMesa;
import com.arcana.backend.table.model.StatusSolicitacao;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.repository.SolicitacaoEntradaRepository;
import com.arcana.backend.user.FotoDePerfilAlteradaEvent;
import com.arcana.backend.user.UsuarioRenomeadoEvent;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.FotoDePerfilService;
import com.arcana.backend.user.service.RegrasDePapel;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MesaService {

    private final MesaRepository mesaRepository;
    private final PersonagemRepository personagemRepository;
    private final SolicitacaoEntradaRepository solicitacaoRepository;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;
    private final SessoesAtivasDeMesa sessoesAtivas;
    private final RolagemDeFichaRepository rolagemDeFichaRepository;
    private final FotoDoPersonagemService fotoDoPersonagemService;
    private final RegrasDePapel regrasDePapel;
    private final FotoDePerfilService fotoDePerfilService;
    private final CapaDaMesaService capaDaMesaService;

    public MesaService(MesaRepository mesaRepository,
                       PersonagemRepository personagemRepository,
                       SolicitacaoEntradaRepository solicitacaoRepository,
                       Clock clock,
                       ApplicationEventPublisher eventPublisher,
                       SessoesAtivasDeMesa sessoesAtivas,
                       RolagemDeFichaRepository rolagemDeFichaRepository,
                       FotoDoPersonagemService fotoDoPersonagemService,
                       RegrasDePapel regrasDePapel,
                       FotoDePerfilService fotoDePerfilService,
                       CapaDaMesaService capaDaMesaService) {
        this.mesaRepository = mesaRepository;
        this.personagemRepository = personagemRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
        this.sessoesAtivas = sessoesAtivas;
        this.rolagemDeFichaRepository = rolagemDeFichaRepository;
        this.fotoDoPersonagemService = fotoDoPersonagemService;
        this.regrasDePapel = regrasDePapel;
        this.fotoDePerfilService = fotoDePerfilService;
        this.capaDaMesaService = capaDaMesaService;
    }

    private MesaResponseDto resposta(Mesa mesa) {
        return MesaResponseDto.from(mesa, fotoDePerfilService.atualizacoes(idsDosParticipantes(List.of(mesa))),
                estadoDaCapa(mesa));
    }

    private EstadoDaCapa estadoDaCapa(Mesa mesa) {
        if (mesa.getId() == null) {
            return null;
        }
        return capaDaMesaService.estados(List.of(mesa.getId())).get(mesa.getId());
    }

    private Set<Long> idsDosParticipantes(List<Mesa> mesas) {
        return mesas.stream()
                .flatMap(mesa -> mesa.getParticipants().stream())
                .map(Participante::getUserId)
                .collect(Collectors.toSet());
    }

    /** Lista todas as mesas (frontend usa GET /api/tables sem filtro) */
    public List<MesaResponseDto> listarTodas() {
        List<Mesa> mesas = mesaRepository.findAll();
        Map<Long, LocalDateTime> fotos = fotoDePerfilService.atualizacoes(idsDosParticipantes(mesas));
        Map<Long, EstadoDaCapa> capas = capaDaMesaService.estados(mesas.stream().map(Mesa::getId).toList());
        return mesas.stream()
                .map(mesa -> MesaResponseDto.from(mesa, fotos, capas.get(mesa.getId())))
                .toList();
    }

    /** Busca mesa por ID */
    public MesaResponseDto buscarPorId(Long id) {
        Mesa mesa = findOrThrow(id);
        return resposta(mesa);
    }

    /** Cria uma nova mesa — o mestre entra automaticamente como participante */
    @Transactional
    public MesaResponseDto criar(MesaRequestDto dto, Usuario mestre) {
        regrasDePapel.exigirCriarMesa(mestre);
        Long masterId = mestre.getId();
        String masterName = mestre.getUsername();

        Mesa mesa = new Mesa();
        mesa.setName(dto.name());
        mesa.setDescription(dto.description());
        mesa.setMasterId(masterId);
        mesa.setMasterName(masterName);
        mesa.setStatus(StatusMesa.ABERTA);

        // Mestre já entra na mesa ao criar
        mesa.getParticipants().add(
                new Participante(masterId, masterName, "MESTRE", null));

        if (dto.npcIds() != null) {
            dto.npcIds().stream().distinct().forEach(npcId -> {
                validarNpcProprioDoMestre(npcId, masterId);
                mesa.getNpcIds().add(npcId);
            });
        }

        return resposta(mesaRepository.save(mesa));
    }

    @Transactional
    public AcessoMesaDto validarAcessoAoChat(Long mesaId, Usuario usuario) {
        Mesa mesa = findOrThrow(mesaId);
        Long userId = usuario.getId();

        if (mesa.getStatus() == StatusMesa.ENCERRADA) {
            throw new RegraDeNegocioException("A mesa está encerrada.");
        }

        Participante participante = mesa.getParticipants().stream()
                .filter(p -> p.getUserId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("Apenas participantes da mesa podem entrar no chat."));
        regrasDePapel.exigirPapelParaEntrarNaMesa(usuario, userId.equals(mesa.getMasterId()));

        return new AcessoMesaDto(
                mesaId, userId, participante.getDisplayName(), participante.getRole(), mesa.getStatus());
    }

    @Transactional
    public SolicitacaoEntradaResponseDto solicitarEntrada(
            Long mesaId, Usuario jogador, Long characterId) {

        regrasDePapel.exigirEntrarEmMesaComoJogador(jogador);
        Long userId = jogador.getId();
        String displayName = jogador.getUsername();

        Mesa mesa = findOrThrow(mesaId);

        if (participaDaMesa(mesa, userId)) {
            throw new RegraDeNegocioException("Você já participa desta mesa.");
        }

        if (mesa.getStatus() != StatusMesa.ABERTA) {
            throw new RegraDeNegocioException("A mesa não está aberta para novos jogadores.");
        }

        if (solicitacaoRepository.existsByMesaIdAndUserIdAndStatus(mesaId, userId, StatusSolicitacao.PENDENTE)) {
            throw new RegraDeNegocioException("Você já tem uma solicitação pendente nesta mesa.");
        }

        validarEsperaAposRecusa(mesaId, userId);
        validarPersonagemProprioEJogavel(characterId, userId);

        SolicitacaoEntrada solicitacao = new SolicitacaoEntrada(mesaId, userId, displayName, characterId);
        SolicitacaoEntradaResponseDto resposta = paraResposta(solicitacaoRepository.save(solicitacao));
        eventPublisher.publishEvent(NotificacaoDeUsuarioEvent.para(
                new MensagemDoCanal(TipoMensagemDoCanal.SOLICITACAO_ENTRADA_RECEBIDA, resposta), mesa.getMasterId()));
        return resposta;
    }

    public SolicitacaoEntradaResponseDto buscarMinhaSolicitacao(Long mesaId, Long userId) {
        findOrThrow(mesaId);
        return solicitacaoRepository.findFirstByMesaIdAndUserIdOrderByCreatedAtDesc(mesaId, userId)
                .map(this::paraResposta)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhuma solicitação de entrada nesta mesa."));
    }

    public List<SolicitacaoEntradaResponseDto> listarSolicitacoesPendentesDoMestre(Long masterId) {
        return mesaRepository.findByMasterId(masterId).stream()
                .flatMap(mesa -> solicitacaoRepository
                        .findByMesaIdAndStatusOrderByCreatedAtAsc(mesa.getId(), StatusSolicitacao.PENDENTE).stream())
                .map(this::paraResposta)
                .toList();
    }

    public List<SolicitacaoEntradaResponseDto> listarSolicitacoesPendentes(Long mesaId, Long masterId) {
        Mesa mesa = findOrThrow(mesaId);
        validarMestreDaMesa(mesa, masterId, "Apenas o mestre pode ver as solicitações de entrada.");

        return solicitacaoRepository.findByMesaIdAndStatusOrderByCreatedAtAsc(mesaId, StatusSolicitacao.PENDENTE)
                .stream()
                .map(this::paraResposta)
                .toList();
    }

    @Transactional
    public SolicitacaoEntradaResponseDto aceitarSolicitacao(Long mesaId, Long solicitacaoId, Long masterId) {
        Mesa mesa = findOrThrow(mesaId);
        validarMestreDaMesa(mesa, masterId, "Apenas o mestre pode aceitar solicitações de entrada.");
        SolicitacaoEntrada solicitacao = buscarSolicitacaoPendenteDaMesa(mesaId, solicitacaoId);

        if (mesa.getStatus() != StatusMesa.ABERTA) {
            throw new RegraDeNegocioException("A mesa não está aberta para novos jogadores.");
        }

        Long characterId = solicitacao.getCharacterId();
        if (characterId != null) {
            validarPersonagemProprioEJogavel(characterId, solicitacao.getUserId());
        }

        if (!participaDaMesa(mesa, solicitacao.getUserId())) {
            incluirJogador(mesa, solicitacao.getUserId(), solicitacao.getDisplayName(), characterId);
        }

        return decidir(solicitacao, StatusSolicitacao.ACEITA);
    }

    @Transactional
    public void incluirJogadorConvidadoPeloMestre(Long mesaId, Long userId, String displayName, Long characterId) {
        Mesa mesa = findOrThrow(mesaId);

        if (mesa.getStatus() != StatusMesa.ABERTA) {
            throw new RegraDeNegocioException("A mesa não está aberta para novos jogadores.");
        }
        if (participaDaMesa(mesa, userId)) {
            throw new RegraDeNegocioException("Você já participa desta mesa.");
        }
        validarPersonagemProprioEJogavel(characterId, userId);

        incluirJogador(mesa, userId, displayName, characterId);
        solicitacaoRepository.findFirstByMesaIdAndUserIdOrderByCreatedAtDesc(mesaId, userId)
                .filter(solicitacao -> solicitacao.getStatus() == StatusSolicitacao.PENDENTE)
                .ifPresent(solicitacao -> decidir(solicitacao, StatusSolicitacao.ACEITA));
    }

    private void incluirJogador(Mesa mesa, Long userId, String displayName, Long characterId) {
        mesa.getParticipants().add(new Participante(userId, displayName, "JOGADOR", characterId));
        mesaRepository.save(mesa);
        eventPublisher.publishEvent(new ParticipantesAlteradosEvent(mesa.getId()));
    }

    @Transactional
    public SolicitacaoEntradaResponseDto recusarSolicitacao(Long mesaId, Long solicitacaoId, Long masterId) {
        Mesa mesa = findOrThrow(mesaId);
        validarMestreDaMesa(mesa, masterId, "Apenas o mestre pode recusar solicitações de entrada.");
        SolicitacaoEntrada solicitacao = buscarSolicitacaoPendenteDaMesa(mesaId, solicitacaoId);

        return decidir(solicitacao, StatusSolicitacao.RECUSADA);
    }

    public PersonagemResponseDto buscarFichaDeParticipante(Long mesaId, Long characterId, Long usuarioId) {
        return PersonagemResponseDto.from(buscarPersonagemDeParticipante(mesaId, characterId, usuarioId, false));
    }

    public List<RolagemDeFichaDto> buscarRolagensDeFichaDeParticipante(Long mesaId, Long characterId, Long masterId) {
        Long personagemId = buscarPersonagemDeParticipante(mesaId, characterId, masterId, true).getId();
        return rolagemDeFichaRepository.historico(personagemId).stream()
                .map(RolagemDeFichaDto::from)
                .toList();
    }

    public Optional<FotoDoPersonagemDto> buscarFotoDeParticipante(Long mesaId, Long characterId, Long usuarioId) {
        Long personagemId = buscarPersonagemDeParticipante(mesaId, characterId, usuarioId, false).getId();
        return fotoDoPersonagemService.buscarDePersonagem(personagemId);
    }

    private Personagem buscarPersonagemDeParticipante(Long mesaId, Long characterId, Long usuarioId, boolean somenteMestre) {
        Mesa mesa = findOrThrow(mesaId);
        if (somenteMestre) {
            validarMestreDaMesa(mesa, usuarioId, "Apenas o mestre da mesa pode ver o histórico de rolagens dos participantes.");
        } else if (!participaDaMesa(mesa, usuarioId) && !mesa.getMasterId().equals(usuarioId)) {
            throw new AccessDeniedException("Apenas quem participa da mesa pode ver as fichas dos jogadores.");
        }

        Participante participante = mesa.getParticipants().stream()
                .filter(p -> "JOGADOR".equals(p.getRole()))
                .filter(p -> characterId.equals(p.getCharacterId()))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Nenhum participante desta mesa usa o personagem " + characterId + "."));

        Personagem personagem = personagemRepository.findById(characterId)
                .filter(p -> p.getOwner().getId().equals(participante.getUserId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Personagem não encontrado: " + characterId));

        return personagem;
    }

    @Transactional(readOnly = true)
    public Long mestreDaMesa(Long mesaId) {
        return findOrThrow(mesaId).getMasterId();
    }

    @Transactional(readOnly = true)
    public Set<Long> jogadoresDaMesa(Long mesaId) {
        return mesaRepository.findById(mesaId)
                .map(mesa -> mesa.getParticipants().stream()
                        .filter(p -> "JOGADOR".equals(p.getRole()))
                        .map(Participante::getUserId)
                        .collect(Collectors.toSet()))
                .orElse(Set.of());
    }

    @Transactional
    public FichaDeParticipante buscarFichaDoJogadorNaMesa(Long mesaId, Long jogadorId) {
        Mesa mesa = findOrThrow(mesaId);

        Participante participante = buscarParticipante(mesa, jogadorId)
                .filter(p -> "JOGADOR".equals(p.getRole()))
                .orElseThrow(() -> new RegraDeNegocioException("Este jogador não participa da mesa."));

        if (participante.getCharacterId() == null) {
            throw new RegraDeNegocioException(participante.getDisplayName() + " ainda não escolheu um personagem para a mesa.");
        }

        Personagem personagem = personagemRepository.findById(participante.getCharacterId())
                .filter(p -> p.getOwner().getId().equals(jogadorId))
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Personagem não encontrado: " + participante.getCharacterId()));

        return FichaDeParticipante.from(jogadorId, participante.getDisplayName(), personagem);
    }

    @Transactional
    public FichaDeParticipante buscarFichaDeNpcDaMesa(Long mesaId, Long npcId, Long mestreId) {
        Mesa mesa = findOrThrow(mesaId);
        validarMestreDaMesa(mesa, mestreId, "Apenas o mestre da mesa pode usar os NPCs da mesa.");

        if (!mesa.getNpcIds().contains(npcId)) {
            throw new RegraDeNegocioException("Este NPC não está vinculado à mesa.");
        }

        Personagem personagem = personagemRepository.findById(npcId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Personagem não encontrado: " + npcId));
        regrasDePapel.exigirFichaDoMestreNaMesa(personagem);
        String nomeDoMestre = buscarParticipante(mesa, mestreId)
                .map(Participante::getDisplayName)
                .orElse("Mestre");

        return FichaDeParticipante.from(mestreId, nomeDoMestre, personagem);
    }

    @Transactional
    public AlvoDeStatus buscarAlvoDeStatus(Long mesaId, Long personagemId) {
        Mesa mesa = findOrThrow(mesaId);
        Personagem personagem = personagemRepository.findById(personagemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Personagem não encontrado: " + personagemId));

        Long donoId = personagem.getOwner().getId();
        boolean doMestre = donoId.equals(mesa.getMasterId()) && personagem.getKind() != TipoJogador.PLAYER;
        boolean emUsoNaMesa = mesa.getParticipants().stream().anyMatch(p ->
                "JOGADOR".equals(p.getRole())
                        && donoId.equals(p.getUserId())
                        && personagemId.equals(p.getCharacterId()));
        if (!doMestre && !emUsoNaMesa) {
            throw new RegraDeNegocioException("Esta ficha não está em uso nesta mesa.");
        }
        return new AlvoDeStatus(personagemId, personagem.getName(), doMestre, donoId);
    }

    @Transactional
    public MesaResponseDto trocarPersonagem(Long mesaId, Long userId, Long characterId) {
        Mesa mesa = findOrThrow(mesaId);

        Participante participante = mesa.getParticipants().stream()
                .filter(p -> p.getUserId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new RegraDeNegocioException(
                        "Você ainda não participa desta mesa. Envie uma solicitação de entrada."));

        if (characterId != null) {
            validarPersonagemProprioEJogavel(characterId, userId);
        }

        participante.setCharacterId(characterId);
        MesaResponseDto resposta = resposta(mesaRepository.save(mesa));
        eventPublisher.publishEvent(new ParticipantesAlteradosEvent(mesaId));
        return resposta;
    }

    /** Jogador sai da mesa — o mestre não pode sair pelo mesmo endpoint */
    @Transactional
    public MesaResponseDto sair(Long mesaId, Long userId) {
        Mesa mesa = findOrThrow(mesaId);

        if (mesa.getMasterId().equals(userId)) {
            throw new RegraDeNegocioException("O mestre não pode sair da própria mesa.");
        }

        Participante participante = buscarParticipante(mesa, userId)
                .orElseThrow(() -> new RegraDeNegocioException("Você não participa desta mesa."));

        return removerParticipanteDaMesa(mesa, participante, false);
    }

    @Transactional
    public MesaResponseDto removerParticipante(Long mesaId, Long userId, Long masterId) {
        Mesa mesa = findOrThrow(mesaId);
        validarMestreDaMesa(mesa, masterId, "Apenas o mestre pode remover participantes da mesa.");

        if (mesa.getMasterId().equals(userId)) {
            throw new RegraDeNegocioException("O mestre não pode remover a si mesmo da mesa.");
        }

        Participante participante = buscarParticipante(mesa, userId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Este usuário não participa da mesa: " + userId));

        return removerParticipanteDaMesa(mesa, participante, true);
    }

    private MesaResponseDto removerParticipanteDaMesa(Mesa mesa, Participante participante, boolean removidoPeloMestre) {
        mesa.getParticipants().remove(participante);
        MesaResponseDto resposta = resposta(mesaRepository.save(mesa));
        eventPublisher.publishEvent(new ParticipanteRemovidoEvent(
                mesa.getId(), participante.getUserId(), participante.getDisplayName(), removidoPeloMestre));
        return resposta;
    }

    /** Atualiza o status da mesa (ABERTA → EM_ANDAMENTO → ENCERRADA) */
    @Transactional
    public MesaResponseDto atualizarStatus(Long mesaId, StatusMesa novoStatus, Long masterId) {
        Mesa mesa = findOrThrow(mesaId);

        if (!mesa.getMasterId().equals(masterId)) {
            throw new AccessDeniedException("Apenas o mestre pode alterar o status da mesa.");
        }

        if (novoStatus == null) {
            throw new IllegalArgumentException("Informe o novo status da mesa.");
        }

        if (mesa.getStatus() == StatusMesa.ENCERRADA) {
            throw new RegraDeNegocioException("Uma mesa encerrada não pode ser reaberta.");
        }

        if (mesa.getStatus() == novoStatus) {
            return resposta(mesa);
        }

        mesa.setStatus(novoStatus);
        MesaResponseDto resposta = resposta(mesaRepository.save(mesa));
        eventPublisher.publishEvent(new MesaStatusAlteradoEvent(mesaId, novoStatus));
        return resposta;
    }

    /** Associa um NPC (não-jogador) à mesa — apenas o mestre, e apenas NPCs próprios */
    @Transactional
    public MesaResponseDto adicionarNpc(Long mesaId, Long npcId, Long masterId) {
        Mesa mesa = findOrThrow(mesaId);

        if (!mesa.getMasterId().equals(masterId)) {
            throw new AccessDeniedException("Apenas o mestre pode gerenciar NPCs da mesa.");
        }

        validarNpcProprioDoMestre(npcId, masterId);

        if (!mesa.getNpcIds().contains(npcId)) {
            mesa.getNpcIds().add(npcId);
        }

        return resposta(mesaRepository.save(mesa));
    }

    /** Remove um NPC da mesa — apenas o mestre */
    @Transactional
    public MesaResponseDto removerNpc(Long mesaId, Long npcId, Long masterId) {
        Mesa mesa = findOrThrow(mesaId);

        if (!mesa.getMasterId().equals(masterId)) {
            throw new AccessDeniedException("Apenas o mestre pode gerenciar NPCs da mesa.");
        }

        mesa.getNpcIds().remove(npcId);
        return resposta(mesaRepository.save(mesa));
    }

    @EventListener
    @Transactional
    public void aoRenomearUsuario(UsuarioRenomeadoEvent evento) {
        Long usuarioId = evento.usuarioId();
        Set<Mesa> alteradas = new LinkedHashSet<>();
        for (Mesa mesa : mesaRepository.findByMasterId(usuarioId)) {
            mesa.setMasterName(evento.novoNome());
            alteradas.add(mesa);
        }
        for (Mesa mesa : mesaRepository.findByParticipantsUserId(usuarioId)) {
            mesa.getParticipants().stream()
                    .filter(participante -> participante.getUserId().equals(usuarioId))
                    .forEach(participante -> participante.setDisplayName(evento.novoNome()));
            alteradas.add(mesa);
        }
        for (Mesa mesa : alteradas) {
            mesaRepository.save(mesa);
            eventPublisher.publishEvent(new ParticipantesAlteradosEvent(mesa.getId()));
        }
        List<SolicitacaoEntrada> pendentes =
                solicitacaoRepository.findByUserIdAndStatus(usuarioId, StatusSolicitacao.PENDENTE);
        pendentes.forEach(solicitacao -> solicitacao.setDisplayName(evento.novoNome()));
        solicitacaoRepository.saveAll(pendentes);
    }

    @EventListener
    @Transactional(readOnly = true)
    public void aoAlterarFotoDePerfil(FotoDePerfilAlteradaEvent evento) {
        Set<Long> mesas = new LinkedHashSet<>();
        mesaRepository.findByMasterId(evento.usuarioId()).forEach(mesa -> mesas.add(mesa.getId()));
        mesaRepository.findByParticipantsUserId(evento.usuarioId()).forEach(mesa -> mesas.add(mesa.getId()));
        mesas.forEach(mesaId -> eventPublisher.publishEvent(new ParticipantesAlteradosEvent(mesaId)));
    }

    @Transactional
    public void removerVinculosDoUsuario(Long userId) {
        for (Mesa mesa : mesaRepository.findByMasterId(userId)) {
            solicitacaoRepository.deleteByMesaId(mesa.getId());
            mesaRepository.delete(mesa);
            eventPublisher.publishEvent(new MesaStatusAlteradoEvent(mesa.getId(), StatusMesa.ENCERRADA));
        }

        for (Mesa mesa : mesaRepository.findByParticipantsUserId(userId)) {
            buscarParticipante(mesa, userId)
                    .ifPresent(participante -> removerParticipanteDaMesa(mesa, participante, false));
        }

        solicitacaoRepository.deleteByUserId(userId);
    }

    @Transactional
    public Mesa encerrarPelaModeracao(Long mesaId, String aviso) {
        Mesa mesa = findOrThrow(mesaId);
        if (mesa.getStatus() == StatusMesa.ENCERRADA) {
            throw new RegraDeNegocioException("Esta mesa já está encerrada.");
        }
        mesa.setStatus(StatusMesa.ENCERRADA);
        Mesa salva = mesaRepository.save(mesa);
        eventPublisher.publishEvent(new MesaStatusAlteradoEvent(mesaId, StatusMesa.ENCERRADA, aviso));
        return salva;
    }

    @Transactional
    public Mesa excluirPelaModeracao(Long mesaId, String aviso) {
        Mesa mesa = findOrThrow(mesaId);
        eventPublisher.publishEvent(new SessaoEncerradaPelaModeracaoEvent(mesaId, aviso));
        solicitacaoRepository.deleteByMesaId(mesaId);
        mesaRepository.delete(mesa);
        eventPublisher.publishEvent(new MesaStatusAlteradoEvent(mesaId, StatusMesa.ENCERRADA, aviso));
        return mesa;
    }

    /** Remove a mesa (apenas o mestre pode fazer isso) */
    @Transactional
    public void deletar(Long mesaId, Long masterId) {
        Mesa mesa = findOrThrow(mesaId);

        if (!mesa.getMasterId().equals(masterId)) {
            throw new AccessDeniedException("Apenas o mestre pode excluir a mesa.");
        }

        if (sessoesAtivas.possuiSessaoAtiva(mesaId)) {
            throw new RegraDeNegocioException(
                    "A mesa tem uma sessão ativa. Encerre a sessão antes de excluir a mesa.");
        }

        mesaRepository.delete(mesa);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Mesa findOrThrow(Long id) {
        return mesaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Mesa não encontrada: " + id));
    }

    private void validarMestreDaMesa(Mesa mesa, Long userId, String mensagem) {
        if (!mesa.getMasterId().equals(userId)) {
            throw new AccessDeniedException(mensagem);
        }
    }

    private SolicitacaoEntrada buscarSolicitacaoPendenteDaMesa(Long mesaId, Long solicitacaoId) {
        SolicitacaoEntrada solicitacao = solicitacaoRepository.findById(solicitacaoId)
                .filter(s -> s.getMesaId().equals(mesaId))
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Solicitação não encontrada nesta mesa: " + solicitacaoId));

        if (solicitacao.getStatus() != StatusSolicitacao.PENDENTE) {
            throw new RegraDeNegocioException("Esta solicitação já foi decidida.");
        }

        return solicitacao;
    }

    private SolicitacaoEntradaResponseDto decidir(SolicitacaoEntrada solicitacao, StatusSolicitacao decisao) {
        solicitacao.setStatus(decisao);
        solicitacao.setDecidedAt(agora());
        return paraResposta(solicitacaoRepository.save(solicitacao));
    }

    private void validarEsperaAposRecusa(Long mesaId, Long userId) {
        solicitacaoRepository.findFirstByMesaIdAndUserIdOrderByCreatedAtDesc(mesaId, userId)
                .map(ultima -> ultima.tempoAteNovaSolicitacao(agora()))
                .filter(restante -> !restante.isZero())
                .ifPresent(restante -> {
                    long minutos = Math.max(1, (restante.toSeconds() + 59) / 60);
                    throw new RegraDeNegocioException(
                            "Sua solicitação foi recusada. Você poderá solicitar novamente em "
                                    + minutos + (minutos == 1 ? " minuto." : " minutos."));
                });
    }

    private SolicitacaoEntradaResponseDto paraResposta(SolicitacaoEntrada solicitacao) {
        return SolicitacaoEntradaResponseDto.from(solicitacao, agora());
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(clock);
    }

    private boolean participaDaMesa(Mesa mesa, Long userId) {
        return buscarParticipante(mesa, userId).isPresent();
    }

    private Optional<Participante> buscarParticipante(Mesa mesa, Long userId) {
        return mesa.getParticipants().stream().filter(p -> p.getUserId().equals(userId)).findFirst();
    }

    private void validarPersonagemProprioEJogavel(Long characterId, Long userId) {
        Personagem personagem = personagemRepository.findById(characterId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Personagem não encontrado: " + characterId));

        if (!personagem.getOwner().getId().equals(userId)) {
            throw new AccessDeniedException("Personagem não pertence a este usuário.");
        }

        regrasDePapel.exigirFichaDeJogadorNaMesa(personagem);
    }

    private void validarNpcProprioDoMestre(Long npcId, Long masterId) {
        Personagem personagem = personagemRepository.findById(npcId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Personagem não encontrado: " + npcId));

        if (!personagem.getOwner().getId().equals(masterId)) {
            throw new AccessDeniedException("NPC não pertence a este mestre.");
        }

        regrasDePapel.exigirFichaDoMestreNaMesa(personagem);
    }
}
