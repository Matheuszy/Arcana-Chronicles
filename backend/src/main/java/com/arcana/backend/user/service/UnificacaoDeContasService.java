package com.arcana.backend.user.service;

import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.config.security.TokenService;
import com.arcana.backend.table.SessoesAtivasDeMesa;
import com.arcana.backend.user.dto.request.UnificarContasRequestDto;
import com.arcana.backend.user.dto.response.LoginResponseDto;
import com.arcana.backend.user.dto.response.UnificacaoPendenteDto;
import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.TransferenciaDeConta;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

@Service
public class UnificacaoDeContasService {

    private final UsuarioRepositorie usuarioRepositorie;
    private final TransferenciaDeConta transferenciaDeConta;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final SessoesAtivasDeMesa sessoesAtivas;
    private final Clock clock;

    public UnificacaoDeContasService(UsuarioRepositorie usuarioRepositorie,
                                     TransferenciaDeConta transferenciaDeConta,
                                     PasswordEncoder passwordEncoder,
                                     TokenService tokenService,
                                     SessoesAtivasDeMesa sessoesAtivas,
                                     Clock clock) {
        this.usuarioRepositorie = usuarioRepositorie;
        this.transferenciaDeConta = transferenciaDeConta;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.sessoesAtivas = sessoesAtivas;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<UnificacaoPendenteDto> buscarPendente(Long usuarioId) {
        Usuario contaAtual = buscarConta(usuarioId);
        return outraContaDoMesmoEmail(contaAtual).map(outra -> UnificacaoPendenteDto.entre(contaAtual, outra));
    }

    @Transactional
    public LoginResponseDto unificar(Long usuarioId, UnificarContasRequestDto dto) {
        Usuario contaAtual = buscarConta(usuarioId);
        Usuario outraConta = outraContaDoMesmoEmail(contaAtual)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Não há outra conta com o seu email para unificar."));

        if (sessoesAtivas.usuarioEmSessao(contaAtual.getId()) || sessoesAtivas.usuarioEmSessao(outraConta.getId())) {
            throw new RegraDeNegocioException("Saia das mesas com as duas contas antes de unificá-las.");
        }
        if (!passwordEncoder.matches(dto.senhaDaOutraConta(), outraConta.getPassword())) {
            throw new IllegalArgumentException("A senha da outra conta não confere.");
        }
        Set<Long> idsDoPar = Set.of(contaAtual.getId(), outraConta.getId());
        usuarioRepositorie.findByUsernameIgnoreCase(dto.username())
                .filter(dono -> !idsDoPar.contains(dono.getId()))
                .ifPresent(dono -> {
                    throw new RegraDeNegocioException("O usuário \"" + dto.username() + "\" já existe. Escolha outro nome.");
                });

        Usuario destino = contaAtual.getPapel() == PapelUsuario.JOGADOR ? contaAtual : outraConta;
        Usuario origem = destino == contaAtual ? outraConta : contaAtual;
        PapelUsuario papelAtivo = contaAtual.getPapelAtivo();
        String senhaCriptografada = passwordEncoder.encode(dto.novaSenha());

        transferenciaDeConta.unificar(origem.getId(), destino.getId(), dto.username(), senhaCriptografada,
                papelAtivo, LocalDateTime.now(clock));

        Usuario unificada = new Usuario(dto.username(), destino.getEmail(), senhaCriptografada);
        unificada.setId(destino.getId());
        unificada.setPapelAtivo(papelAtivo);
        return new LoginResponseDto(unificada.getId(), unificada.getUsername(), unificada.getEmail(), papelAtivo,
                tokenService.gerarToken(unificada), false);
    }

    private Usuario buscarConta(Long usuarioId) {
        return usuarioRepositorie.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + usuarioId));
    }

    private Optional<Usuario> outraContaDoMesmoEmail(Usuario conta) {
        return usuarioRepositorie.findFirstByEmailIgnoreCaseAndIdNot(conta.getEmail(), conta.getId());
    }
}
