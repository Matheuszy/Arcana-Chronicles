package com.arcana.backend.user.service;

import com.arcana.backend.character.repository.PersonagemRepository;
import com.arcana.backend.config.exception.CredenciaisInvalidasException;
import com.arcana.backend.config.security.ContasAutenticaveis;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.config.security.TokenService;
import com.arcana.backend.table.SessoesAtivasDeMesa;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.service.MesaService;
import com.arcana.backend.user.UsuarioRenomeadoEvent;
import com.arcana.backend.user.dto.request.AtualizarUsuarioRequestDto;
import com.arcana.backend.user.dto.request.LoginRequestDto;
import com.arcana.backend.user.dto.request.UsuarioRequestDto;
import com.arcana.backend.user.dto.response.LoginResponseDto;
import com.arcana.backend.user.dto.response.ResumoDeExclusaoDto;
import com.arcana.backend.user.dto.response.UsuarioResponseDto;
import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UsuarioService {

    private static final int TENTATIVAS_DE_CODIGO_AMIGO = 10;

    private final UsuarioRepositorie usuarioRepositorie;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final MesaService mesaService;
    private final SessoesAtivasDeMesa sessoesAtivas;
    private final GeradorCodigoAmigo geradorCodigoAmigo;
    private final PersonagemRepository personagemRepository;
    private final MesaRepository mesaRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final String hashParaComparacaoFalsa;
    private final ContasAutenticaveis contasAutenticaveis;

    public UsuarioService(UsuarioRepositorie usuarioRepositorie,
                          PasswordEncoder passwordEncoder,
                          TokenService tokenService,
                          MesaService mesaService,
                          SessoesAtivasDeMesa sessoesAtivas,
                          GeradorCodigoAmigo geradorCodigoAmigo,
                          PersonagemRepository personagemRepository,
                          MesaRepository mesaRepository,
                          ApplicationEventPublisher eventPublisher,
                          ContasAutenticaveis contasAutenticaveis) {
        this.usuarioRepositorie = usuarioRepositorie;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.mesaService = mesaService;
        this.sessoesAtivas = sessoesAtivas;
        this.geradorCodigoAmigo = geradorCodigoAmigo;
        this.personagemRepository = personagemRepository;
        this.mesaRepository = mesaRepository;
        this.eventPublisher = eventPublisher;
        this.hashParaComparacaoFalsa = passwordEncoder.encode(UUID.randomUUID().toString());
        this.contasAutenticaveis = contasAutenticaveis;
    }

    /** Cadastra um novo usuário com senha criptografada em BCrypt */
    @Transactional
    public UsuarioResponseDto criar(UsuarioRequestDto dto) {
        if (usuarioRepositorie.findByUsernameIgnoreCase(dto.username()).isPresent()) {
            throw usuarioJaExiste(dto.username());
        }
        if (usuarioRepositorie.existsByEmailIgnoreCase(dto.email())) {
            throw emailJaUsado();
        }

        String encodedPassword = passwordEncoder.encode(dto.password());
        Usuario usuario = new Usuario(dto.username(), dto.email(), encodedPassword);
        usuario.setCodigoAmigo(gerarCodigoAmigoUnico());
        return UsuarioResponseDto.from(usuarioRepositorie.save(usuario));
    }

    /**
     * Autentica usuário e retorna dados com Token JWT.
     */
    public LoginResponseDto login(LoginRequestDto dto) {
        Usuario usuario = usuarioRepositorie.findByUsername(dto.username()).orElse(null);

        if (usuario == null) {
            passwordEncoder.matches(dto.password(), hashParaComparacaoFalsa);
            throw new CredenciaisInvalidasException("Usuário ou senha inválidos.");
        }

        if (!passwordEncoder.matches(dto.password(), usuario.getPassword())) {
            throw new CredenciaisInvalidasException("Usuário ou senha inválidos.");
        }

        contasAutenticaveis.exigirNaoSuspensa(usuario);
        return respostaDeLogin(usuario);
    }

    /** Busca dados públicos do usuário por ID */
    public UsuarioResponseDto buscarPorId(Long id, Long usuarioAutenticadoId) {
        validarDono(id, usuarioAutenticadoId);
        Usuario usuario = usuarioRepositorie.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));
        return UsuarioResponseDto.from(usuario);
    }

    /** Atualiza username, email e senha */
    @Transactional
    public LoginResponseDto atualizar(Long id, AtualizarUsuarioRequestDto dto, Long usuarioAutenticadoId) {
        validarDono(id, usuarioAutenticadoId);
        Usuario usuario = usuarioRepositorie.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));

        usuarioRepositorie.findByUsernameIgnoreCase(dto.username())
                .filter(outro -> !outro.getId().equals(id))
                .ifPresent(outro -> {
                    throw usuarioJaExiste(dto.username());
                });
        if (!dto.email().equalsIgnoreCase(usuario.getEmail()) && usuarioRepositorie.existsByEmailIgnoreCase(dto.email())) {
            throw emailJaUsado();
        }

        String nomeAnterior = usuario.getUsername();
        usuario.setUsername(dto.username());
        usuario.setEmail(dto.email());
        if (dto.password() != null && !dto.password().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(dto.password()));
        }

        Usuario salvo = usuarioRepositorie.save(usuario);
        if (!nomeAnterior.equals(salvo.getUsername())) {
            eventPublisher.publishEvent(new UsuarioRenomeadoEvent(salvo.getId(), nomeAnterior, salvo.getUsername()));
        }
        return respostaDeLogin(salvo);
    }

    private LoginResponseDto respostaDeLogin(Usuario usuario) {
        boolean unificacaoPendente = usuarioRepositorie
                .findFirstByEmailIgnoreCaseAndIdNot(usuario.getEmail(), usuario.getId())
                .isPresent();
        return new LoginResponseDto(usuario.getId(), usuario.getUsername(), usuario.getEmail(),
                usuario.getPapelAtivo(), tokenService.gerarToken(usuario), unificacaoPendente);
    }

    @Transactional
    public LoginResponseDto trocarPapelAtivo(Long usuarioId, PapelUsuario papel) {
        if (sessoesAtivas.usuarioEmSessao(usuarioId)) {
            throw new RegraDeNegocioException("Você está em uma mesa. Saia da mesa para trocar de papel.");
        }
        Usuario usuario = usuarioRepositorie.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + usuarioId));
        usuario.setPapelAtivo(papel);
        return respostaDeLogin(usuarioRepositorie.save(usuario));
    }

    /** Remove o usuário e todos os seus personagens (cascade) */
    @Transactional(readOnly = true)
    public ResumoDeExclusaoDto resumoDaExclusao(Long id, Long usuarioAutenticadoId) {
        validarDonoDoRecurso(id, usuarioAutenticadoId);
        return new ResumoDeExclusaoDto(
                personagemRepository.findByOwnerId(id).size(),
                mesaRepository.findByMasterId(id).size());
    }

    @Transactional
    public void deletar(Long id, Long usuarioAutenticadoId) {
        validarDonoDoRecurso(id, usuarioAutenticadoId);
        excluirConta(id);
    }

    @Transactional
    public void excluirConta(Long id) {
        if (!usuarioRepositorie.existsById(id)) {
            throw new RecursoNaoEncontradoException("Usuário não encontrado: " + id);
        }
        mesaService.removerVinculosDoUsuario(id);
        usuarioRepositorie.deleteById(id);
    }

    @Transactional
    public UsuarioResponseDto regenerarCodigoAmigo(Long id, Long usuarioAutenticadoId) {
        validarDonoDoRecurso(id, usuarioAutenticadoId);
        Usuario usuario = usuarioRepositorie.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));

        usuario.setCodigoAmigo(gerarCodigoAmigoUnico());
        return UsuarioResponseDto.from(usuarioRepositorie.save(usuario));
    }

    private String gerarCodigoAmigoUnico() {
        for (int tentativa = 0; tentativa < TENTATIVAS_DE_CODIGO_AMIGO; tentativa++) {
            String codigo = geradorCodigoAmigo.gerar();
            if (!usuarioRepositorie.existsByCodigoAmigo(codigo)) {
                return codigo;
            }
        }
        throw new IllegalStateException("Não foi possível gerar um código de amigo único.");
    }

    private RegraDeNegocioException usuarioJaExiste(String username) {
        return new RegraDeNegocioException("O usuário \"" + username + "\" já existe. Escolha outro nome.");
    }

    private RegraDeNegocioException emailJaUsado() {
        return new RegraDeNegocioException("Este email já está em uso por outra conta.");
    }

    private void validarDono(Long id, Long usuarioAutenticadoId) {
        if (!id.equals(usuarioAutenticadoId)) {
            throw new AccessDeniedException("Usuário não pode acessar dados de outro usuário.");
        }
    }

    private void validarDonoDoRecurso(Long id, Long usuarioAutenticadoId) {
        validarDono(id, usuarioAutenticadoId);
        if (sessoesAtivas.usuarioEmSessao(id)) {
            throw new RegraDeNegocioException("Você está em uma mesa. Saia da mesa para acessar os dados da conta.");
        }
    }
}

