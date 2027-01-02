package com.arcana.backend;

import com.arcana.backend.config.security.ContasAutenticaveis;
import com.arcana.backend.character.model.Personagem;
import com.arcana.backend.character.repository.PersonagemRepository;
import com.arcana.backend.config.exception.RegraDeNegocioException;
import com.arcana.backend.config.security.TokenService;
import com.arcana.backend.table.SessoesAtivasDeMesa;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.service.MesaService;
import com.arcana.backend.user.dto.request.AtualizarUsuarioRequestDto;
import com.arcana.backend.user.dto.request.LoginRequestDto;
import com.arcana.backend.user.dto.request.UsuarioRequestDto;
import com.arcana.backend.user.dto.response.LoginResponseDto;
import com.arcana.backend.user.dto.response.ResumoDeExclusaoDto;
import com.arcana.backend.user.dto.response.UsuarioResponseDto;
import com.arcana.backend.user.model.PapelUsuario;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import com.arcana.backend.user.service.GeradorCodigoAmigo;
import com.arcana.backend.user.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.arcana.backend.user.UsuarioRenomeadoEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepositorie repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    @Mock
    private MesaService mesaService;

    @Mock
    private SessoesAtivasDeMesa sessoesAtivas;

    @Mock
    private GeradorCodigoAmigo geradorCodigoAmigo;

    @Mock
    private PersonagemRepository personagemRepository;

    @Mock
    private MesaRepository mesaRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ContasAutenticaveis contasAutenticaveis;

    @InjectMocks
    private UsuarioService service;

    @Test
    void deveCadastrarUsuario() {
        UsuarioRequestDto dto = new UsuarioRequestDto("joao", "joao@gmail.com", "12334");
        Usuario newUser = new Usuario("joao", "joao@gmail.com", "encodedPassword");

        when(passwordEncoder.encode("12334")).thenReturn("encodedPassword");
        when(repository.save(any(Usuario.class))).thenReturn(newUser);

        UsuarioResponseDto dtoReturn = service.criar(dto);

        assertNotNull(dtoReturn);
        assertEquals("joao@gmail.com", dtoReturn.email());

        verify(passwordEncoder).encode("12334");
        verify(repository).save(any(Usuario.class));
    }

    @Test
    void deveComecarTodaContaNovaComOPapelJogador() {
        UsuarioRequestDto dto = new UsuarioRequestDto("gandalf", "gandalf@arcana.com", "123456");

        when(passwordEncoder.encode("123456")).thenReturn("encodedPassword");
        when(repository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UsuarioResponseDto dtoReturn = service.criar(dto);

        assertEquals(PapelUsuario.JOGADOR, dtoReturn.papel());
    }

    @Test
    void deveTrocarOPapelAtivoDevolvendoNovaSessao() {
        Usuario usuario = usuarioComId(1L, "joao", "joao@arcana.com");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.save(usuario)).thenReturn(usuario);
        when(tokenService.gerarToken(usuario)).thenReturn("token");

        LoginResponseDto resposta = service.trocarPapelAtivo(1L, PapelUsuario.MESTRE);

        assertEquals(PapelUsuario.MESTRE, usuario.getPapelAtivo());
        assertEquals(PapelUsuario.JOGADOR, usuario.getPapel());
        assertEquals(PapelUsuario.MESTRE, resposta.papel());
        assertEquals("token", resposta.token());
    }

    @Test
    void deveRecusarTrocaDePapelDuranteUmaSessaoDeMesa() {
        when(sessoesAtivas.usuarioEmSessao(1L)).thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> service.trocarPapelAtivo(1L, PapelUsuario.MESTRE));
        verify(repository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoUsernameJaExistir() {
        UsuarioRequestDto dto = new UsuarioRequestDto("theron", "joao@gmail.com", "12334");
        Usuario existsUser = new Usuario("theron", "joao@gmail.com", "12334");

        when(repository.findByUsernameIgnoreCase(dto.username())).thenReturn(Optional.of(existsUser));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            service.criar(dto);
        });

        assertEquals("O usuário \"theron\" já existe. Escolha outro nome.", exception.getMessage());
        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void deveAutenticarELogarUsuarioComTokenJwt() {
        LoginRequestDto loginDto = new LoginRequestDto("joao", "12334");
        Usuario user = new Usuario("joao", "joao@gmail.com", "encodedPassword", PapelUsuario.MESTRE);
        user.setId(1L);

        when(repository.findByUsername("joao")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("12334", "encodedPassword")).thenReturn(true);
        when(tokenService.gerarToken(user)).thenReturn("mocked-jwt-token");

        LoginResponseDto loginResponse = service.login(loginDto);

        assertNotNull(loginResponse);
        assertEquals("joao", loginResponse.username());
        assertEquals("mocked-jwt-token", loginResponse.token());
        assertEquals(1L, loginResponse.id());
        assertEquals(PapelUsuario.MESTRE, loginResponse.papel());
    }

    @Test
    void deveCompararSenhaMesmoQuandoUsuarioNaoExisteParaNaoRevelarContas() {
        when(repository.findByUsername("fantasma")).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> service.login(new LoginRequestDto("fantasma", "qualquer")));

        assertEquals("Usuário ou senha inválidos.", exception.getMessage());
        verify(passwordEncoder).matches(eq("qualquer"), any());
    }

    @Test
    void deveLancarExcecaoQuandoSenhaInvalidaNoLogin() {
        LoginRequestDto loginDto = new LoginRequestDto("joao", "senha_errada");
        Usuario user = new Usuario("joao", "joao@gmail.com", "encodedPassword");

        when(repository.findByUsername("joao")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senha_errada", "encodedPassword")).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            service.login(loginDto);
        });

        assertEquals("Usuário ou senha inválidos.", exception.getMessage());
    }

    @Test
    void devePermitirBuscarPorIdQuandoForOProprioUsuario() {
        Usuario user = new Usuario("joao", "joao@gmail.com", "encodedPassword");
        user.setId(1L);

        when(repository.findById(1L)).thenReturn(Optional.of(user));

        UsuarioResponseDto dto = service.buscarPorId(1L, 1L);

        assertEquals("joao", dto.username());
    }

    @Test
    void deveNegarBuscarPorIdDeOutroUsuario() {
        assertThrows(AccessDeniedException.class, () -> service.buscarPorId(1L, 2L));
        verify(repository, never()).findById(any());
    }

    @Test
    void deveNegarAtualizarDadosDeOutroUsuario() {
        AtualizarUsuarioRequestDto dto = new AtualizarUsuarioRequestDto("joao", "joao@gmail.com", "123456");

        assertThrows(AccessDeniedException.class, () -> service.atualizar(1L, dto, 2L));
        verify(repository, never()).findById(any());
    }

    @Test
    void deveGerarCodigoDeAmigoAoCadastrar() {
        when(passwordEncoder.encode("123456")).thenReturn("hash");
        when(geradorCodigoAmigo.gerar()).thenReturn("7K9MX2QP");
        when(repository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UsuarioResponseDto criado = service.criar(
                new UsuarioRequestDto("aria", "aria@arcana.com", "123456"));

        assertEquals("ARC-7K9M-X2QP", criado.codigoAmigo());
    }

    @Test
    void deveGerarOutroCodigoDeAmigoQuandoHouverColisao() {
        when(passwordEncoder.encode("123456")).thenReturn("hash");
        when(geradorCodigoAmigo.gerar()).thenReturn("AAAAAAAA", "BBBBBBBB");
        when(repository.existsByCodigoAmigo("AAAAAAAA")).thenReturn(true);
        when(repository.existsByCodigoAmigo("BBBBBBBB")).thenReturn(false);
        when(repository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UsuarioResponseDto criado = service.criar(
                new UsuarioRequestDto("aria", "aria@arcana.com", "123456"));

        assertEquals("ARC-BBBB-BBBB", criado.codigoAmigo());
    }

    @Test
    void deveFalharQuandoNaoConseguirGerarCodigoDeAmigoUnico() {
        when(passwordEncoder.encode("123456")).thenReturn("hash");
        when(geradorCodigoAmigo.gerar()).thenReturn("AAAAAAAA");
        when(repository.existsByCodigoAmigo("AAAAAAAA")).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.criar(
                new UsuarioRequestDto("aria", "aria@arcana.com", "123456")));
        verify(repository, never()).save(any());
    }

    @Test
    void deveRegenerarCodigoDeAmigoInvalidandoOAnterior() {
        Usuario usuario = usuarioComId(1L, "joao", "joao@arcana.com");
        usuario.setCodigoAmigo("AAAAAAAA");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(geradorCodigoAmigo.gerar()).thenReturn("CCCCDDDD");
        when(repository.save(usuario)).thenReturn(usuario);

        UsuarioResponseDto resposta = service.regenerarCodigoAmigo(1L, 1L);

        assertEquals("CCCCDDDD", usuario.getCodigoAmigo());
        assertEquals("ARC-CCCC-DDDD", resposta.codigoAmigo());
    }

    @Test
    void deveNegarRegenerarCodigoDeAmigoDeOutroUsuario() {
        assertThrows(AccessDeniedException.class, () -> service.regenerarCodigoAmigo(1L, 2L));
        verify(repository, never()).save(any());
    }

    @Test
    void deveNegarRegenerarCodigoDeAmigoDuranteSessaoDeMesa() {
        when(sessoesAtivas.usuarioEmSessao(1L)).thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> service.regenerarCodigoAmigo(1L, 1L));
        verify(repository, never()).save(any());
    }

    private Usuario usuarioComId(Long id, String username, String email) {
        Usuario usuario = new Usuario(username, email, "hash-antigo", PapelUsuario.JOGADOR);
        usuario.setId(id);
        return usuario;
    }

    @Test
    void deveAtualizarNomeEEmailSemExigirNovaSenha() {
        clearInvocations(passwordEncoder);
        Usuario usuario = usuarioComId(1L, "joao", "joao@arcana.com");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.findByUsernameIgnoreCase("joao2")).thenReturn(Optional.empty());
        when(repository.existsByEmailIgnoreCase("novo@arcana.com")).thenReturn(false);
        when(repository.save(usuario)).thenReturn(usuario);

        when(tokenService.gerarToken(usuario)).thenReturn("token-novo");

        LoginResponseDto resposta = service.atualizar(1L,
                new AtualizarUsuarioRequestDto("joao2", "novo@arcana.com", null), 1L);

        assertEquals("joao2", resposta.username());
        assertEquals("novo@arcana.com", resposta.email());
        assertEquals("token-novo", resposta.token());
        assertEquals("hash-antigo", usuario.getPassword());
        assertEquals(PapelUsuario.JOGADOR, usuario.getPapel());
        assertEquals(PapelUsuario.JOGADOR, usuario.getPapelAtivo());
        verify(passwordEncoder, never()).encode(any());
        verify(eventPublisher).publishEvent(new UsuarioRenomeadoEvent(1L, "joao", "joao2"));
    }

    @Test
    void deveNaoAvisarRenomeQuandoONomeNaoMuda() {
        Usuario usuario = usuarioComId(1L, "joao", "joao@arcana.com");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.findByUsernameIgnoreCase("joao")).thenReturn(Optional.of(usuario));
        when(repository.save(usuario)).thenReturn(usuario);

        service.atualizar(1L, new AtualizarUsuarioRequestDto("joao", "joao@arcana.com", null), 1L);

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void deveTrocarASenhaQuandoUmaNovaForInformada() {
        Usuario usuario = usuarioComId(1L, "joao", "joao@arcana.com");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.findByUsernameIgnoreCase("joao")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode("segredo1")).thenReturn("hash-novo");
        when(repository.save(usuario)).thenReturn(usuario);

        service.atualizar(1L, new AtualizarUsuarioRequestDto("joao", "joao@arcana.com", "segredo1"), 1L);

        assertEquals("hash-novo", usuario.getPassword());
    }

    @Test
    void deveRecusarAtualizacaoComUsernameOuEmailDeOutraConta() {
        Usuario usuario = usuarioComId(1L, "joao", "joao@arcana.com");
        Usuario outro = usuarioComId(2L, "maria", "maria@arcana.com");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.findByUsernameIgnoreCase("maria")).thenReturn(Optional.of(outro));
        when(repository.findByUsernameIgnoreCase("joao")).thenReturn(Optional.of(usuario));
        when(repository.existsByEmailIgnoreCase("maria@arcana.com")).thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(1L,
                new AtualizarUsuarioRequestDto("maria", "joao@arcana.com", null), 1L));
        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(1L,
                new AtualizarUsuarioRequestDto("joao", "maria@arcana.com", null), 1L));
        verify(repository, never()).save(any());
    }

    @Test
    void deveRecusarNovaContaComEmailJaUsadoPorContaDeQualquerPapel() {
        when(repository.findByUsernameIgnoreCase("gandalf2")).thenReturn(Optional.empty());
        when(repository.existsByEmailIgnoreCase("gandalf@arcana.com")).thenReturn(true);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.criar(
                new UsuarioRequestDto("gandalf2", "Gandalf@Arcana.com", "123456")));

        assertEquals("Este email já está em uso por outra conta.", erro.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void devePermitirQueUmaContaComParAtualizeOsDadosMantendoOEmailCompartilhado() {
        Usuario usuario = usuarioComId(1L, "joao", "joao@arcana.com");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.findByUsernameIgnoreCase("joao")).thenReturn(Optional.of(usuario));
        when(repository.save(usuario)).thenReturn(usuario);
        when(repository.findFirstByEmailIgnoreCaseAndIdNot("joao@arcana.com", 1L))
                .thenReturn(Optional.of(usuarioComId(2L, "joao_mestre", "joao@arcana.com")));

        LoginResponseDto resposta = service.atualizar(1L,
                new AtualizarUsuarioRequestDto("joao", "joao@arcana.com", null), 1L);

        assertTrue(resposta.unificacaoPendente());
        verify(repository, never()).existsByEmailIgnoreCase(any());
    }

    @Test
    void deveRecusarUsernameRepetidoMesmoComOutrasMaiusculas() {
        when(repository.findByUsernameIgnoreCase("Theron"))
                .thenReturn(Optional.of(usuarioComId(1L, "theron", "theron@arcana.com")));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.criar(
                new UsuarioRequestDto("Theron", "outro@arcana.com", "123456")));

        assertEquals("O usuário \"Theron\" já existe. Escolha outro nome.", erro.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void deveRecusarCadastroComEmailJaUsado() {
        when(repository.findByUsernameIgnoreCase("novo")).thenReturn(Optional.empty());
        when(repository.existsByEmailIgnoreCase("joao@arcana.com")).thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> service.criar(
                new UsuarioRequestDto("novo", "joao@arcana.com", "123456")));
        verify(repository, never()).save(any());
    }

    @Test
    void devePermitirVerERenomearMasNaoExcluirAContaEnquantoOUsuarioEstaEmUmaMesa() {
        Usuario usuario = usuarioComId(1L, "joao", "joao@arcana.com");
        when(sessoesAtivas.usuarioEmSessao(1L)).thenReturn(true);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.findByUsernameIgnoreCase("joana")).thenReturn(Optional.empty());
        when(repository.save(usuario)).thenReturn(usuario);

        assertEquals("joao", service.buscarPorId(1L, 1L).username());
        service.atualizar(1L, new AtualizarUsuarioRequestDto("joana", "joao@arcana.com", null), 1L);

        assertEquals("joana", usuario.getUsername());
        assertThrows(RegraDeNegocioException.class, () -> service.deletar(1L, 1L));
        verify(mesaService, never()).removerVinculosDoUsuario(any());
        verify(repository, never()).deleteById(any());
    }

    @Test
    void deveLimparMesasEParticipacoesAntesDeExcluirAConta() {
        when(repository.existsById(1L)).thenReturn(true);

        service.deletar(1L, 1L);

        var ordem = inOrder(mesaService, repository);
        ordem.verify(mesaService).removerVinculosDoUsuario(1L);
        ordem.verify(repository).deleteById(1L);
    }

    @Test
    void deveInformarQuantasFichasEMesasSeraoApagadasNaExclusao() {
        when(personagemRepository.findByOwnerId(1L)).thenReturn(List.of(mock(Personagem.class), mock(Personagem.class)));
        when(mesaRepository.findByMasterId(1L)).thenReturn(List.of(mock(Mesa.class)));

        assertEquals(new ResumoDeExclusaoDto(2, 1), service.resumoDaExclusao(1L, 1L));
    }

    @Test
    void deveNegarResumoDeExclusaoDeOutroUsuario() {
        assertThrows(AccessDeniedException.class, () -> service.resumoDaExclusao(1L, 2L));
        verifyNoInteractions(personagemRepository, mesaRepository);
    }

    @Test
    void deveNegarDeletarContaDeOutroUsuario() {
        assertThrows(AccessDeniedException.class, () -> service.deletar(1L, 2L));
        verify(repository, never()).deleteById(any());
    }
}

